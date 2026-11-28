package com.example.in_keyboardtranslation.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class SpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: Pair<String, String>? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                pendingUtterance?.let { (text, langCode) ->
                    pendingUtterance = null
                    speak(text, langCode)
                }
            }
        }
    }

    fun speak(text: String, languageCode: String) {
        if (text.isBlank()) return
        val engine = tts ?: return
        if (!isReady) {
            pendingUtterance = text to languageCode
            return
        }
        val locale = Locale.forLanguageTag(
            if (languageCode == "zh") "zh-CN" else languageCode
        )
        val availability = engine.isLanguageAvailable(locale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = locale
        } else {
            engine.language = Locale.getDefault()
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
