package com.example.in_keyboardtranslation.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class TranslationRecord(
    val id: String = UUID.randomUUID().toString(),
    val sourceText: String,
    val translatedText: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val fromKeyboardPopup: Boolean = false
)

class HistoryRepository(context: Context) {
    private val historyFile = File(context.filesDir, "translation_history.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _records = MutableStateFlow<List<TranslationRecord>>(emptyList())
    val records: StateFlow<List<TranslationRecord>> = _records.asStateFlow()

    init {
        scope.launch {
            _records.value = readFromDisk()
        }
    }

    fun addRecord(
        sourceText: String,
        translatedText: String,
        sourceLangCode: String,
        targetLangCode: String,
        fromKeyboardPopup: Boolean
    ): TranslationRecord {
        val cleanSource = sourceText.trim()
        val cleanTranslated = translatedText.trim()
        val existing = _records.value.find {
            it.sourceText == cleanSource &&
                it.translatedText == cleanTranslated &&
                it.sourceLangCode == sourceLangCode &&
                it.targetLangCode == targetLangCode
        }
        val newRecord = if (existing != null) {
            existing.copy(
                timestampMillis = System.currentTimeMillis(),
                fromKeyboardPopup = existing.fromKeyboardPopup || fromKeyboardPopup
            )
        } else {
            TranslationRecord(
                sourceText = cleanSource,
                translatedText = cleanTranslated,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                fromKeyboardPopup = fromKeyboardPopup
            )
        }

        _records.update { current ->
            val filtered = current.filterNot { it.id == newRecord.id }
            (listOf(newRecord) + filtered).take(MAX_RECORDS)
        }
        persistAsync()
        return newRecord
    }

    fun toggleFavorite(id: String) {
        _records.update { list ->
            list.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
        }
        persistAsync()
    }

    fun deleteRecord(id: String) {
        _records.update { list -> list.filterNot { it.id == id } }
        persistAsync()
    }

    fun clearHistory(keepFavorites: Boolean) {
        _records.update { list ->
            if (keepFavorites) list.filter { it.isFavorite } else emptyList()
        }
        persistAsync()
    }

    private fun persistAsync() {
        val snapshot = _records.value
        scope.launch {
            writeToDisk(snapshot)
        }
    }

    private fun readFromDisk(): List<TranslationRecord> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val raw = historyFile.readText()
            if (raw.isBlank()) return emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        TranslationRecord(
                            id = obj.getString("id"),
                            sourceText = obj.getString("sourceText"),
                            translatedText = obj.getString("translatedText"),
                            sourceLangCode = obj.getString("sourceLangCode"),
                            targetLangCode = obj.getString("targetLangCode"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            fromKeyboardPopup = obj.optBoolean("fromKeyboardPopup", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeToDisk(records: List<TranslationRecord>) {
        runCatching {
            val array = JSONArray()
            records.forEach { record ->
                array.put(
                    JSONObject().apply {
                        put("id", record.id)
                        put("sourceText", record.sourceText)
                        put("translatedText", record.translatedText)
                        put("sourceLangCode", record.sourceLangCode)
                        put("targetLangCode", record.targetLangCode)
                        put("timestampMillis", record.timestampMillis)
                        put("isFavorite", record.isFavorite)
                        put("fromKeyboardPopup", record.fromKeyboardPopup)
                    }
                )
            }
            historyFile.writeText(array.toString())
        }
    }

    private companion object {
        const val MAX_RECORDS = 150
    }
}
