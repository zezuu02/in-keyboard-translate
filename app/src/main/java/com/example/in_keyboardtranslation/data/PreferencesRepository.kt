package com.example.in_keyboardtranslation.data

import android.content.Context
import android.content.SharedPreferences
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import androidx.core.content.edit

data class AppPreferences(
    val sourceLanguageCode: String = SupportedLanguages.AUTO_DETECT_CODE,
    val targetLanguageCode: String = TranslateLanguage.CHINESE,
    val fallbackTargetLanguageCode: String = TranslateLanguage.ENGLISH,
    val recentTargetLanguages: List<String> = DEFAULT_RECENTS,
    val wifiOnlyDownload: Boolean = false,
    val autoTranslateInApp: Boolean = true,
    val showPlaygroundCard: Boolean = true,
    val copyAlsoWhenReplacing: Boolean = false,
    val recentEmojis: List<String> = DEFAULT_EMOJIS,
    val nepaliCloudEnabled: Boolean = false
) {
    companion object {
        val DEFAULT_RECENTS = listOf(
            TranslateLanguage.CHINESE,
            TranslateLanguage.SPANISH,
            TranslateLanguage.FRENCH,
            TranslateLanguage.JAPANESE,
            TranslateLanguage.KOREAN,
            TranslateLanguage.GERMAN,
            TranslateLanguage.ARABIC,
            TranslateLanguage.HINDI
        )
        val DEFAULT_EMOJIS = listOf(
            "😂", "❤️", "👍", "🙏", "😭", "🔥", "✨", "😊",
            "🥰", "😍", "🤣", "👌", "🎉", "💯", "😅", "🤔"
        )
    }
}

class PreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("translation_prefs", Context.MODE_PRIVATE)
    private val cloudPrefs = context.getSharedPreferences("translation_cloud", Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadFromPrefs())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private fun loadFromPrefs(): AppPreferences {
        val recentRaw = prefs.getString(KEY_RECENT_TARGETS, null)
        val recents = if (recentRaw.isNullOrBlank()) {
            AppPreferences.DEFAULT_RECENTS
        } else {
            recentRaw.split(",").filter { it.isNotBlank() }.distinct()
                .ifEmpty { AppPreferences.DEFAULT_RECENTS }
        }
        val emojisRaw = prefs.getString(KEY_RECENT_EMOJIS, null)
        val recentEmojis = if (emojisRaw.isNullOrBlank()) {
            AppPreferences.DEFAULT_EMOJIS
        } else {
            emojisRaw.split("|").filter { it.isNotBlank() }.distinct()
                .ifEmpty { AppPreferences.DEFAULT_EMOJIS }
        }
        return AppPreferences(
            sourceLanguageCode = prefs.getString(
                KEY_SOURCE_LANG,
                SupportedLanguages.AUTO_DETECT_CODE
            ) ?: SupportedLanguages.AUTO_DETECT_CODE,
            targetLanguageCode = prefs.getString(
                KEY_TARGET_LANG,
                TranslateLanguage.CHINESE
            ) ?: TranslateLanguage.CHINESE,
            fallbackTargetLanguageCode = prefs.getString(
                KEY_FALLBACK_TARGET_LANG,
                TranslateLanguage.ENGLISH
            ) ?: TranslateLanguage.ENGLISH,
            recentTargetLanguages = recents,
            wifiOnlyDownload = prefs.getBoolean(KEY_WIFI_ONLY, false),
            autoTranslateInApp = prefs.getBoolean(KEY_AUTO_TRANSLATE, true),
            showPlaygroundCard = prefs.getBoolean(KEY_SHOW_PLAYGROUND, true),
            copyAlsoWhenReplacing = prefs.getBoolean(KEY_COPY_ON_REPLACE, false),
            recentEmojis = recentEmojis,
            nepaliCloudEnabled = nepaliCloudApiKey() != null
        )
    }

    fun nepaliCloudApiKey(): String? = cloudPrefs.getString(KEY_CLOUD_API_KEY, null)
        ?.takeIf { it.isNotBlank() }

    fun setNepaliCloudApiKey(apiKey: String?) {
        val key = apiKey?.trim()?.takeIf { it.isNotEmpty() }
        cloudPrefs.edit { putString(KEY_CLOUD_API_KEY, key) }
        _preferences.update { it.copy(nepaliCloudEnabled = key != null) }
    }

    fun setSourceLanguage(code: String) {
        prefs.edit { putString(KEY_SOURCE_LANG, code) }
        _preferences.update { it.copy(sourceLanguageCode = code) }
    }

    fun setTargetLanguage(code: String) {
        val updatedRecents = (listOf(code) + _preferences.value.recentTargetLanguages)
            .distinct()
            .take(8)
        prefs.edit {
            putString(KEY_TARGET_LANG, code)
            putString(KEY_RECENT_TARGETS, updatedRecents.joinToString(","))
        }
        _preferences.update {
            it.copy(
                targetLanguageCode = code,
                recentTargetLanguages = updatedRecents
            )
        }
    }

    fun setFallbackTargetLanguage(code: String) {
        prefs.edit { putString(KEY_FALLBACK_TARGET_LANG, code) }
        _preferences.update { it.copy(fallbackTargetLanguageCode = code) }
    }

    fun swapLanguages(resolvedSourceCode: String? = null) {
        val current = _preferences.value
        val newTarget = when {
            current.sourceLanguageCode != SupportedLanguages.AUTO_DETECT_CODE -> current.sourceLanguageCode
            resolvedSourceCode != null && resolvedSourceCode != current.targetLanguageCode -> resolvedSourceCode
            current.targetLanguageCode != TranslateLanguage.ENGLISH -> TranslateLanguage.ENGLISH
            else -> current.fallbackTargetLanguageCode
        }
        val newSource = current.targetLanguageCode
        val updatedRecents = (listOf(newTarget) + current.recentTargetLanguages)
            .distinct()
            .take(8)
        prefs.edit {
            putString(KEY_SOURCE_LANG, newSource)
            putString(KEY_TARGET_LANG, newTarget)
            putString(KEY_RECENT_TARGETS, updatedRecents.joinToString(","))
        }
        _preferences.update {
            it.copy(
                sourceLanguageCode = newSource,
                targetLanguageCode = newTarget,
                recentTargetLanguages = updatedRecents
            )
        }
    }

    fun setWifiOnlyDownload(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_WIFI_ONLY, enabled) }
        _preferences.update { it.copy(wifiOnlyDownload = enabled) }
    }

    fun setAutoTranslateInApp(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_TRANSLATE, enabled) }
        _preferences.update { it.copy(autoTranslateInApp = enabled) }
    }

    fun setShowPlaygroundCard(show: Boolean) {
        prefs.edit { putBoolean(KEY_SHOW_PLAYGROUND, show) }
        _preferences.update { it.copy(showPlaygroundCard = show) }
    }

    fun setCopyAlsoWhenReplacing(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_COPY_ON_REPLACE, enabled) }
        _preferences.update { it.copy(copyAlsoWhenReplacing = enabled) }
    }

    fun recordRecentEmoji(emoji: String) {
        val updated = (listOf(emoji) + _preferences.value.recentEmojis)
            .distinct()
            .take(24)
        prefs.edit { putString(KEY_RECENT_EMOJIS, updated.joinToString("|")) }
        _preferences.update { it.copy(recentEmojis = updated) }
    }

    private companion object {
        const val KEY_CLOUD_API_KEY = "api_key"
        const val KEY_SOURCE_LANG = "source_lang"
        const val KEY_TARGET_LANG = "target_lang"
        const val KEY_FALLBACK_TARGET_LANG = "fallback_target_lang"
        const val KEY_RECENT_TARGETS = "recent_targets"
        const val KEY_RECENT_EMOJIS = "recent_emojis"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_AUTO_TRANSLATE = "auto_translate"
        const val KEY_SHOW_PLAYGROUND = "show_playground"
        const val KEY_COPY_ON_REPLACE = "copy_on_replace"
    }
}
