package com.example.in_keyboardtranslation

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.example.in_keyboardtranslation.translation.TranslationOutcome
import com.example.in_keyboardtranslation.translation.TranslationStage
import com.example.in_keyboardtranslation.tts.SpeechHelper
import com.example.in_keyboardtranslation.ui.components.LanguagePickerSheet
import com.example.in_keyboardtranslation.ui.components.LanguageSelectorBar
import com.example.in_keyboardtranslation.ui.theme.InkeyboardTranslationTheme

private enum class PopupPickerTarget {
    SOURCE,
    TARGET
}

class TranslateActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val selectedText = intent
            ?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            ?.toString()
            ?.trim()

        if (selectedText.isNullOrEmpty()) {
            Toast.makeText(this, "No text selected", Toast.LENGTH_SHORT).show()
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        val isReadOnly = intent?.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false) ?: false
        val app = application as TranslationApp

        setContent {
            InkeyboardTranslationTheme {
                val preferences by app.preferencesRepository.preferences.collectAsState()
                val downloadedLanguages by app.translationEngine.downloadedLanguages.collectAsState()
                val speechHelper = remember { SpeechHelper(this@TranslateActivity) }

                DisposableEffect(Unit) {
                    onDispose { speechHelper.shutdown() }
                }

                BackHandler {
                    setResult(RESULT_CANCELED)
                    finish()
                }

                TranslatePopupContent(
                    selectedText = selectedText,
                    isReadOnly = isReadOnly,
                    preferences = preferences,
                    downloadedLanguages = downloadedLanguages,
                    app = app,
                    speechHelper = speechHelper,
                    onCopy = { outcome ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Translation", outcome.translatedText)
                        )
                        app.historyRepository.addRecord(
                            sourceText = selectedText,
                            translatedText = outcome.translatedText,
                            sourceLangCode = outcome.effectiveSourceCode,
                            targetLangCode = outcome.effectiveTargetCode,
                            fromKeyboardPopup = true
                        )
                        Toast.makeText(this@TranslateActivity, "Copied translation", Toast.LENGTH_SHORT).show()
                        setResult(RESULT_CANCELED)
                        finish()
                    },
                    onReplace = { outcome ->
                        app.historyRepository.addRecord(
                            sourceText = selectedText,
                            translatedText = outcome.translatedText,
                            sourceLangCode = outcome.effectiveSourceCode,
                            targetLangCode = outcome.effectiveTargetCode,
                            fromKeyboardPopup = true
                        )
                        if (preferences.copyAlsoWhenReplacing) {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Translation", outcome.translatedText)
                            )
                        }
                        val resultIntent = Intent().apply {
                            putExtra(Intent.EXTRA_PROCESS_TEXT, outcome.translatedText)
                        }
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    },
                    onDismiss = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun TranslatePopupContent(
    selectedText: String,
    isReadOnly: Boolean,
    preferences: com.example.in_keyboardtranslation.data.AppPreferences,
    downloadedLanguages: Set<String>,
    app: TranslationApp,
    speechHelper: SpeechHelper,
    onCopy: (TranslationOutcome) -> Unit,
    onReplace: (TranslationOutcome) -> Unit,
    onDismiss: () -> Unit
) {
    var sourceCode by remember { mutableStateOf(preferences.sourceLanguageCode) }
    var targetCode by remember { mutableStateOf(preferences.targetLanguageCode) }
    var pickerTarget by remember { mutableStateOf<PopupPickerTarget?>(null) }

    var isTranslating by remember { mutableStateOf(true) }
    var stageLabel by remember { mutableStateOf("Translating...") }
    var outcome by remember { mutableStateOf<TranslationOutcome?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(sourceCode, targetCode, retryTick) {
        isTranslating = true
        errorMessage = null
        stageLabel = "Translating..."
        val result = app.translationEngine.translate(
            text = selectedText,
            sourceCode = sourceCode,
            targetCode = targetCode,
            fallbackTargetCode = preferences.fallbackTargetLanguageCode,
            wifiOnlyDownload = preferences.wifiOnlyDownload,
            onStageChange = { stage ->
                stageLabel = when (stage) {
                    TranslationStage.DetectingLanguage -> "Detecting language..."
                    is TranslationStage.PreparingModels -> {
                        val names = stage.languageCodes.joinToString(" & ") {
                            SupportedLanguages.findByCode(it).displayName
                        }
                        "Downloading $names pack..."
                    }
                    TranslationStage.Translating -> "Translating..."
                }
            }
        )
        isTranslating = false
        result.onSuccess { res ->
            outcome = res
            errorMessage = null
        }.onFailure { err ->
            outcome = null
            errorMessage = err.localizedMessage ?: "Translation failed. Check internet connection for first-time download."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_app_logo),
                            contentDescription = "App logo",
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Quick Translate",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isReadOnly) "Read-only selection" else "Copy or replace in place",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Language Bar
                LanguageSelectorBar(
                    sourceCode = sourceCode,
                    targetCode = targetCode,
                    detectedSourceCode = outcome?.takeIf { it.wasAutoDetected }?.effectiveSourceCode,
                    onSelectSource = { pickerTarget = PopupPickerTarget.SOURCE },
                    onSelectTarget = { pickerTarget = PopupPickerTarget.TARGET },
                    onSwap = {
                        val oldTarget = targetCode
                        val newTarget = when {
                            sourceCode != SupportedLanguages.AUTO_DETECT_CODE -> sourceCode
                            outcome?.effectiveSourceCode != null && outcome?.effectiveSourceCode != oldTarget ->
                                outcome!!.effectiveSourceCode
                            oldTarget != "en" -> "en"
                            else -> preferences.fallbackTargetLanguageCode
                        }
                        sourceCode = oldTarget
                        targetCode = newTarget
                        app.preferencesRepository.setTargetLanguage(newTarget)
                    }
                )

                // Quick-switch recent target language chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(preferences.recentTargetLanguages, key = { it }) { code ->
                        val item = SupportedLanguages.findByCode(code)
                        FilterChip(
                            selected = code == targetCode,
                            onClick = {
                                targetCode = code
                                app.preferencesRepository.setTargetLanguage(code)
                            },
                            label = { Text("${item.flagEmoji} ${item.displayName}") }
                        )
                    }
                }

                // Original snippet
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val effectiveSrc = outcome?.effectiveSourceCode ?: sourceCode
                        val srcLabel = if (sourceCode == SupportedLanguages.AUTO_DETECT_CODE && outcome != null) {
                            val det = SupportedLanguages.findByCode(effectiveSrc)
                            "Original • Detected ${det.flagEmoji} ${det.displayName}"
                        } else {
                            val src = SupportedLanguages.findByCode(sourceCode)
                            "Original • ${src.flagEmoji} ${src.displayName}"
                        }
                        Text(
                            text = srcLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Translation Result
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val effectiveTarget = outcome?.effectiveTargetCode ?: targetCode
                        val targetItem = SupportedLanguages.findByCode(effectiveTarget)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${targetItem.flagEmoji} ${targetItem.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (outcome != null && !isTranslating) {
                                IconButton(
                                    onClick = {
                                        speechHelper.speak(
                                            outcome!!.translatedText,
                                            outcome!!.effectiveTargetCode
                                        )
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Speak translation",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        when {
                            isTranslating -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stageLabel,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            errorMessage != null -> {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                TextButton(
                                    onClick = { retryTick++ },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Retry")
                                }
                            }
                            outcome != null -> {
                                SelectionContainer {
                                    Text(
                                        text = outcome!!.translatedText,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 160.dp)
                                            .verticalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                // Copy & Replace Action Buttons
                val readyOutcome = outcome?.takeIf { !isTranslating && errorMessage == null }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { readyOutcome?.let(onCopy) },
                        enabled = readyOutcome != null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { readyOutcome?.let(onReplace) },
                        enabled = readyOutcome != null && !isReadOnly,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FindReplace,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Replace", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (isReadOnly) {
                    Text(
                        text = "This text is read-only — tap Copy to put the translation on your clipboard.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    pickerTarget?.let { target ->
        LanguagePickerSheet(
            title = if (target == PopupPickerTarget.SOURCE) "Source language" else "Translate to",
            selectedCode = if (target == PopupPickerTarget.SOURCE) sourceCode else targetCode,
            allowAutoDetect = target == PopupPickerTarget.SOURCE,
            downloadedLanguages = downloadedLanguages,
            onSelect = { chosen ->
                if (target == PopupPickerTarget.SOURCE) {
                    sourceCode = chosen.code
                } else {
                    targetCode = chosen.code
                    app.preferencesRepository.setTargetLanguage(chosen.code)
                }
            },
            onDismiss = { pickerTarget = null }
        )
    }
}
