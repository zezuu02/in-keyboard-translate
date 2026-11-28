package com.example.in_keyboardtranslation.translation

import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface TranslationStage {
    data object DetectingLanguage : TranslationStage
    data class PreparingModels(val languageCodes: List<String>) : TranslationStage
    data object Translating : TranslationStage
}

data class TranslationOutcome(
    val translatedText: String,
    val effectiveSourceCode: String,
    val effectiveTargetCode: String,
    val wasAutoDetected: Boolean,
    val usedFallbackTarget: Boolean
)

class TranslationEngine(private val nepaliCloudApiKey: () -> String?) {
    private val modelManager = RemoteModelManager.getInstance()
    private val languageIdentifier = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(0.45f)
            .build()
    )

    private val translatorCache = mutableMapOf<Pair<String, String>, Translator>()
    private val cacheMutex = Mutex()

    private val _downloadedLanguages = MutableStateFlow<Set<String>>(emptySet())
    val downloadedLanguages: StateFlow<Set<String>> = _downloadedLanguages.asStateFlow()

    private val _downloadingLanguages = MutableStateFlow<Set<String>>(emptySet())
    val downloadingLanguages: StateFlow<Set<String>> = _downloadingLanguages.asStateFlow()

    suspend fun refreshDownloadedModels(): Set<String> = withContext(Dispatchers.IO) {
        val models = runCatching {
            modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        }.rethrowCancellation().getOrDefault(emptySet())
        val codes = models.map { it.language }.toSet()
        _downloadedLanguages.value = codes
        codes
    }

    suspend fun detectLanguage(text: String): String? = withContext(Dispatchers.Default) {
        if (text.isBlank()) return@withContext null
        val tag = runCatching {
            languageIdentifier.identifyLanguage(text).await()
        }.rethrowCancellation().getOrNull() ?: return@withContext null

        if (tag == "und") return@withContext null
        val baseTag = tag.substringBefore('-').lowercase()
        if (baseTag == SupportedLanguages.NEPALI_CODE) return@withContext baseTag
        TranslateLanguage.fromLanguageTag(baseTag)
            ?: TranslateLanguage.fromLanguageTag(tag)
    }

    suspend fun translate(
        text: String,
        sourceCode: String,
        targetCode: String,
        fallbackTargetCode: String,
        wifiOnlyDownload: Boolean,
        onStageChange: (TranslationStage) -> Unit = {}
    ): Result<TranslationOutcome> = runCatching {
        val trimmed = text.trim()
        require(trimmed.isNotEmpty()) { "Input text is empty" }

        val wasAutoDetected = sourceCode == SupportedLanguages.AUTO_DETECT_CODE
        val detectedSource = if (wasAutoDetected) {
            onStageChange(TranslationStage.DetectingLanguage)
            detectLanguage(trimmed)
        } else {
            null
        }
        val resolvedSource = if (!wasAutoDetected) {
            sourceCode
        } else {
            detectedSource ?: if (targetCode == TranslateLanguage.ENGLISH) {
                TranslateLanguage.SPANISH
            } else {
                TranslateLanguage.ENGLISH
            }
        }

        val usedFallbackTarget = wasAutoDetected &&
            resolvedSource == targetCode &&
            fallbackTargetCode != resolvedSource

        val resolvedTarget = if (usedFallbackTarget) {
            fallbackTargetCode
        } else {
            targetCode
        }

        if (resolvedSource == resolvedTarget) {
            return@runCatching TranslationOutcome(
                translatedText = trimmed,
                effectiveSourceCode = resolvedSource,
                effectiveTargetCode = resolvedTarget,
                wasAutoDetected = wasAutoDetected,
                usedFallbackTarget = false
            )
        }

        if (resolvedSource == SupportedLanguages.NEPALI_CODE ||
            resolvedTarget == SupportedLanguages.NEPALI_CODE
        ) {
            onStageChange(TranslationStage.Translating)
            coroutineContext.ensureActive()
            val apiKey = checkNotNull(nepaliCloudApiKey()) {
                "Enable Nepali cloud translation in Languages & Settings."
            }
            val cloudSource = if (wasAutoDetected) detectedSource else sourceCode
            val translated = translateWithGoogleCloud(trimmed, cloudSource, resolvedTarget, apiKey)
            return@runCatching TranslationOutcome(
                translatedText = translated.text,
                effectiveSourceCode = translated.detectedSource ?: resolvedSource,
                effectiveTargetCode = resolvedTarget,
                wasAutoDetected = wasAutoDetected,
                usedFallbackTarget = usedFallbackTarget
            )
        }

        val downloaded = refreshDownloadedModels()
        val missingModels = listOf(resolvedSource, resolvedTarget)
            .distinct()
            .filter { it !in downloaded }

        if (missingModels.isNotEmpty()) {
            onStageChange(TranslationStage.PreparingModels(missingModels))
            _downloadingLanguages.value = _downloadingLanguages.value + missingModels
        }

        try {
            val translator = getOrCreateTranslator(resolvedSource, resolvedTarget)
            val conditions = DownloadConditions.Builder().apply {
                if (wifiOnlyDownload) requireWifi()
            }.build()

            translator.downloadModelIfNeeded(conditions).await()
            if (missingModels.isNotEmpty()) refreshDownloadedModels()

            onStageChange(TranslationStage.Translating)
            val resultText = translator.translate(trimmed).await()

            TranslationOutcome(
                translatedText = resultText,
                effectiveSourceCode = resolvedSource,
                effectiveTargetCode = resolvedTarget,
                wasAutoDetected = wasAutoDetected,
                usedFallbackTarget = usedFallbackTarget
            )
        } finally {
            if (missingModels.isNotEmpty()) {
                _downloadingLanguages.value = _downloadingLanguages.value - missingModels.toSet()
            }
        }
    }.rethrowCancellation()

    suspend fun downloadLanguageModel(
        languageCode: String,
        wifiOnly: Boolean
    ): Result<Unit> = runCatching {
        _downloadingLanguages.value = _downloadingLanguages.value + languageCode
        try {
            val model = TranslateRemoteModel.Builder(languageCode).build()
            val conditions = DownloadConditions.Builder().apply {
                if (wifiOnly) requireWifi()
            }.build()
            modelManager.download(model, conditions).await()
            refreshDownloadedModels()
        } finally {
            _downloadingLanguages.value = _downloadingLanguages.value - languageCode
        }
    }

    suspend fun deleteLanguageModel(languageCode: String): Result<Unit> = runCatching {
        val model = TranslateRemoteModel.Builder(languageCode).build()
        modelManager.deleteDownloadedModel(model).await()
        refreshDownloadedModels()
    }

    private suspend fun getOrCreateTranslator(source: String, target: String): Translator {
        return cacheMutex.withLock {
            val key = source to target
            translatorCache.getOrPut(key) {
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(target)
                    .build()
                Translation.getClient(options)
            }
        }
    }
}

private fun <T> Result<T>.rethrowCancellation(): Result<T> = onFailure {
    if (it is CancellationException) throw it
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}
