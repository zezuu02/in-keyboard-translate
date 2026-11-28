package com.example.in_keyboardtranslation

import android.app.Application
import com.example.in_keyboardtranslation.data.HistoryRepository
import com.example.in_keyboardtranslation.data.PreferencesRepository
import com.example.in_keyboardtranslation.translation.TranslationEngine

class TranslationApp : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var translationEngine: TranslationEngine
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        historyRepository = HistoryRepository(this)
        translationEngine = TranslationEngine(preferencesRepository::nepaliCloudApiKey)
    }
}
