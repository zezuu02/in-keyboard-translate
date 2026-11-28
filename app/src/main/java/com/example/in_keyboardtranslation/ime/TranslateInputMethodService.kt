package com.example.in_keyboardtranslation.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import com.example.in_keyboardtranslation.TranslationApp
import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.example.in_keyboardtranslation.translation.TranslationOutcome
import com.example.in_keyboardtranslation.translation.TranslationStage
import com.example.in_keyboardtranslation.ui.theme.InkeyboardTranslationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class TranslateInputMethodService : InputMethodService() {

    private val lifecycleOwner = ImeLifecycleOwner()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val translationHandler = Handler(Looper.getMainLooper())

    private var uiState by mutableStateOf(KeyboardUiState())
    private var translateJob: Job? = null
    private var lastOutcome: TranslationOutcome? = null
    private var trackedInputBuffer: String = ""
    private var lastTranslatedSource: String = ""
    private var suppressAutoTranslateOnce: Boolean = false
    private var inputViewActive = false
    private var translationAllowed = false
    private var forcePendingTranslation = false
    private val translateField = Runnable {
        val force = forcePendingTranslation
        forcePendingTranslation = false
        translateJob = serviceScope.launch { translateActiveField(force) }
    }

    private val app: TranslationApp
        get() = application as TranslationApp

    override fun onCreate() {
        super.onCreate()
        lifecycleOwner.onCreate()
        syncPreferencesIntoState()
    }

    override fun onCreateInputView(): View {
        lifecycleOwner.attachToDecorView(window?.window?.decorView)
        return ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lifecycleOwner.attachToDecorView(this)
            setContent {
                InkeyboardTranslationTheme {
                    TranslateKeyboardView(
                        state = uiState,
                        onKeyInput = ::handleCharacterInput,
                        onEmojiInput = ::handleEmojiInput,
                        onBackspace = ::handleBackspace,
                        onSpace = { handleCharacterInput(" ") },
                        onActionKey = ::handleActionKey,
                        onSwitchKeyboard = ::switchToNextKeyboard,
                        onShowKeyboardPicker = ::showInputMethodPicker,
                        onReplaceWithTranslation = ::replaceWithTranslatedText,
                        onCopyTranslation = ::copyTranslatedText,
                        onPasteClipboard = ::pasteFromClipboard,
                        onSwapLanguages = ::swapLanguages,
                        onOpenLanguagePicker = { mode ->
                            uiState = uiState.copy(pickerMode = mode)
                        },
                        onSelectLanguage = ::selectLanguage,
                        onSwitchPanel = ::switchPanel
                    )
                }
            }
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        cancelPendingTranslation()
        trackedInputBuffer = ""
        lastTranslatedSource = ""
        lastOutcome = null
        suppressAutoTranslateOnce = false
        translationAllowed = allowsTranslation(attribute)
        uiState = uiState.copy(
            sourceInputPreview = "",
            translatedPreview = "",
            clipboardPreview = "",
            pickerMode = null,
            activePanel = if (uiState.activePanel == KeyboardPanel.CLIPBOARD) {
                KeyboardPanel.LETTERS
            } else {
                uiState.activePanel
            },
            detectedSourceCode = null,
            isTranslating = false,
            errorMessage = null,
            statusMessage = null
        )
        syncPreferencesIntoState(attribute)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        inputViewActive = true
        translationAllowed = allowsTranslation(info)
        syncPreferencesIntoState(info)
        lifecycleOwner.onWindowShown()
        scheduleAutoTranslateFromField(delayMillis = 120L)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        inputViewActive = false
        cancelPendingTranslation()
        lifecycleOwner.onWindowHidden()
    }

    private fun allowsTranslation(info: EditorInfo?): Boolean {
        if (info == null || info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0) {
            return false
        }
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        return when (info.inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> variation != InputType.TYPE_TEXT_VARIATION_PASSWORD &&
                variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD &&
                variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation != InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> true
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        if (suppressAutoTranslateOnce) {
            suppressAutoTranslateOnce = false
            return
        }
        if (uiState.activePanel == KeyboardPanel.EMOJI) {
            return
        }
        if (oldSelStart != newSelStart || oldSelEnd != newSelEnd) {
            scheduleAutoTranslateFromField()
        }
    }

    override fun onDestroy() {
        cancelPendingTranslation()
        serviceScope.cancel()
        lifecycleOwner.onDestroy()
        super.onDestroy()
    }

    private fun syncPreferencesIntoState(info: EditorInfo? = currentInputEditorInfo) {
        val prefs = app.preferencesRepository.preferences.value
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        uiState = uiState.copy(
            sourceLanguageCode = prefs.sourceLanguageCode,
            targetLanguageCode = prefs.targetLanguageCode,
            recentTargetLanguages = prefs.recentTargetLanguages,
            recentEmojis = prefs.recentEmojis,
            translationAllowed = translationAllowed,
            imeAction = action
        )
    }

    private fun refreshClipboardPreview() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val text = runCatching {
            clipboard.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()
        }.getOrNull().orEmpty()
        uiState = uiState.copy(clipboardPreview = text)
    }

    private fun switchPanel(panel: KeyboardPanel) {
        if (panel == KeyboardPanel.CLIPBOARD) {
            refreshClipboardPreview()
        }
        if (panel == KeyboardPanel.EMOJI) {
            // Pause live translation detection while in the emoji panel
            cancelPendingTranslation()
            uiState = uiState.copy(
                activePanel = panel,
                isTranslating = false,
                statusMessage = null
            )
            return
        }
        val wasEmoji = uiState.activePanel == KeyboardPanel.EMOJI
        uiState = uiState.copy(activePanel = panel)
        if (wasEmoji && (panel == KeyboardPanel.LETTERS || panel == KeyboardPanel.SYMBOLS)) {
            // Resume live translation detection when switching back to normal keyboard
            scheduleAutoTranslateFromField(delayMillis = 120L, force = true)
        }
    }

    private fun handleCharacterInput(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        if (translationAllowed) trackedInputBuffer += text
        if (uiState.activePanel != KeyboardPanel.EMOJI) {
            scheduleAutoTranslateFromField()
        }
    }

    private fun handleEmojiInput(emoji: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(emoji, 1)
        if (translationAllowed) trackedInputBuffer += emoji
        app.preferencesRepository.recordRecentEmoji(emoji)
        uiState = uiState.copy(recentEmojis = app.preferencesRepository.preferences.value.recentEmojis)
        // Do NOT trigger translation detection while in the emoji section
    }

    private fun pasteFromClipboard(translateFirst: Boolean) {
        if (translateFirst && !translationAllowed) return
        refreshClipboardPreview()
        val text = uiState.clipboardPreview.trim()
        if (text.isEmpty()) return

        if (!translateFirst) {
            handleCharacterInput(text)
            uiState = uiState.copy(activePanel = KeyboardPanel.LETTERS)
            return
        }

        val prefs = app.preferencesRepository.preferences.value
        cancelPendingTranslation()
        translateJob = serviceScope.launch {
            uiState = uiState.copy(isTranslating = true, statusMessage = "Translating clipboard...")
            val result = app.translationEngine.translate(
                text = text,
                sourceCode = uiState.sourceLanguageCode,
                targetCode = uiState.targetLanguageCode,
                fallbackTargetCode = prefs.fallbackTargetLanguageCode,
                wifiOnlyDownload = prefs.wifiOnlyDownload
            )
            uiState = uiState.copy(isTranslating = false, statusMessage = null)
            result.onSuccess { outcome ->
                currentInputConnection?.commitText(outcome.translatedText, 1)
                trackedInputBuffer += outcome.translatedText
                app.historyRepository.addRecord(
                    sourceText = text,
                    translatedText = outcome.translatedText,
                    sourceLangCode = outcome.effectiveSourceCode,
                    targetLangCode = outcome.effectiveTargetCode,
                    fromKeyboardPopup = true
                )
                uiState = uiState.copy(activePanel = KeyboardPanel.LETTERS)
            }.onFailure { err ->
                uiState = uiState.copy(
                    errorMessage = err.localizedMessage ?: "Translation failed"
                )
            }
        }
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingTextInCodePoints(1, 0)
        }
        if (trackedInputBuffer.isNotEmpty()) {
            trackedInputBuffer = trackedInputBuffer.dropLast(1)
        }
        if (uiState.activePanel != KeyboardPanel.EMOJI) {
            scheduleAutoTranslateFromField()
        }
    }

    private fun handleActionKey() {
        val ic = currentInputConnection ?: return
        val action = uiState.imeAction
        val isMultiLine = (currentInputEditorInfo?.inputType ?: 0) and
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0

        if (isMultiLine && action == EditorInfo.IME_ACTION_NONE) {
            ic.commitText("\n", 1)
            if (translationAllowed) trackedInputBuffer += "\n"
            scheduleAutoTranslateFromField()
            return
        }

        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            sendDefaultEditorAction(true)
        }
    }

    private fun cancelPendingTranslation() {
        translationHandler.removeCallbacks(translateField)
        forcePendingTranslation = false
        translateJob?.cancel()
        translateJob = null
    }

    private fun scheduleAutoTranslateFromField(delayMillis: Long = 350L, force: Boolean = false) {
        if (!inputViewActive || !translationAllowed) return
        translateJob?.cancel()
        translateJob = null
        forcePendingTranslation = forcePendingTranslation || force
        translationHandler.removeCallbacks(translateField)
        translationHandler.postDelayed(translateField, delayMillis)
    }

    private suspend fun translateActiveField(force: Boolean) {
        val fieldText = readActiveTextForTranslation()
        if (fieldText.isBlank()) {
            lastTranslatedSource = ""
            lastOutcome = null
            uiState = uiState.copy(
                sourceInputPreview = "",
                translatedPreview = "",
                detectedSourceCode = null,
                isTranslating = false,
                errorMessage = null,
                statusMessage = null
            )
            return
        }
        if (!force && fieldText == lastTranslatedSource && uiState.translatedPreview.isNotBlank()) {
            uiState = uiState.copy(isTranslating = false, statusMessage = null)
            return
        }
        executeTranslation(fieldText)
    }

    private suspend fun executeTranslation(text: String) {
        val prefs = app.preferencesRepository.preferences.value

        uiState = uiState.copy(
            sourceInputPreview = text,
            translatedPreview = "",
            isTranslating = true,
            errorMessage = null,
            statusMessage = "Translating..."
        )

        val result = app.translationEngine.translate(
            text = text,
            sourceCode = uiState.sourceLanguageCode,
            targetCode = uiState.targetLanguageCode,
            fallbackTargetCode = prefs.fallbackTargetLanguageCode,
            wifiOnlyDownload = prefs.wifiOnlyDownload,
            onStageChange = { stage ->
                val label = when (stage) {
                    TranslationStage.DetectingLanguage -> "Detecting..."
                    is TranslationStage.PreparingModels -> {
                        val names = stage.languageCodes.joinToString(" & ") {
                            SupportedLanguages.findByCode(it).displayName
                        }
                        "Downloading $names..."
                    }
                    TranslationStage.Translating -> "Translating..."
                }
                uiState = uiState.copy(statusMessage = label)
            }
        )

        result.onSuccess { outcome ->
            lastTranslatedSource = text
            lastOutcome = outcome
            uiState = uiState.copy(
                isTranslating = false,
                translatedPreview = outcome.translatedText,
                detectedSourceCode = outcome.takeIf { it.wasAutoDetected }?.effectiveSourceCode,
                errorMessage = null,
                statusMessage = null
            )
        }.onFailure { err ->
            lastOutcome = null
            uiState = uiState.copy(
                isTranslating = false,
                translatedPreview = "",
                errorMessage = err.localizedMessage ?: "Translation failed",
                statusMessage = null
            )
        }
    }

    private fun replaceWithTranslatedText() {
        if (!translationAllowed) return
        val translated = uiState.translatedPreview
        if (translated.isBlank()) return
        val ic = currentInputConnection ?: return
        if (readActiveTextForTranslation() != uiState.sourceInputPreview) {
            scheduleAutoTranslateFromField(delayMillis = 0L)
            return
        }

        suppressAutoTranslateOnce = true
        val selected = ic.getSelectedText(0)

        ic.beginBatchEdit()
        try {
            if (!selected.isNullOrEmpty()) {
                ic.commitText(translated, 1)
            } else {
                val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
                if (extracted?.text != null) {
                    ic.setSelection(extracted.startOffset, extracted.startOffset + extracted.text.length)
                    ic.commitText(translated, 1)
                } else {
                    val beforeLen = ic.getTextBeforeCursor(5000, 0)?.length ?: trackedInputBuffer.length
                    val afterLen = ic.getTextAfterCursor(5000, 0)?.length ?: 0
                    ic.deleteSurroundingText(beforeLen, afterLen)
                    ic.commitText(translated, 1)
                }
            }
        } finally {
            ic.endBatchEdit()
        }

        trackedInputBuffer = translated
        lastTranslatedSource = translated

        if (app.preferencesRepository.preferences.value.copyAlsoWhenReplacing) {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Translation", translated))
        }

        recordTranslation(translated)
    }

    private fun copyTranslatedText() {
        if (!translationAllowed) return
        val translated = uiState.translatedPreview
        if (translated.isBlank()) return
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Translation", translated))
        recordTranslation(translated)
        Toast.makeText(this, "Copied translation", Toast.LENGTH_SHORT).show()
    }

    private fun recordTranslation(translated: String) {
        val outcome = lastOutcome ?: return
        val source = uiState.sourceInputPreview
        if (source.isBlank()) return
        app.historyRepository.addRecord(
            sourceText = source,
            translatedText = translated,
            sourceLangCode = outcome.effectiveSourceCode,
            targetLangCode = outcome.effectiveTargetCode,
            fromKeyboardPopup = true
        )
    }

    private fun swapLanguages() {
        app.preferencesRepository.swapLanguages(lastOutcome?.effectiveSourceCode)
        syncPreferencesIntoState()
        scheduleAutoTranslateFromField(delayMillis = 50L, force = true)
    }

    private fun selectLanguage(mode: KeyboardPickerMode, code: String) {
        if (mode == KeyboardPickerMode.SOURCE) {
            app.preferencesRepository.setSourceLanguage(code)
        } else {
            app.preferencesRepository.setTargetLanguage(code)
        }
        uiState = uiState.copy(pickerMode = null)
        syncPreferencesIntoState()
        scheduleAutoTranslateFromField(delayMillis = 50L, force = true)
    }

    private fun readActiveTextForTranslation(): String {
        val ic = currentInputConnection ?: return trackedInputBuffer.trim()
        val selected = ic.getSelectedText(0)?.toString()?.trim()
        if (!selected.isNullOrEmpty()) return selected

        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        if (extracted != null) {
            trackedInputBuffer = extracted
            return extracted.trim()
        }
        val before = ic.getTextBeforeCursor(5000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(5000, 0)?.toString().orEmpty()
        val combined = before + after
        if (combined.isNotEmpty()) {
            trackedInputBuffer = combined
            return combined.trim()
        }
        return trackedInputBuffer.trim()
    }

    private fun switchToNextKeyboard() {
        val switched = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && switchToNextInputMethod(false)
        if (!switched) {
            showInputMethodPicker()
        }
    }

    private fun showInputMethodPicker() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }
}
