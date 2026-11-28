package com.example.in_keyboardtranslation.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.in_keyboardtranslation.data.AppPreferences
import com.example.in_keyboardtranslation.data.HistoryRepository
import com.example.in_keyboardtranslation.data.PreferencesRepository
import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.example.in_keyboardtranslation.translation.TranslationEngine
import com.example.in_keyboardtranslation.translation.TranslationOutcome
import com.example.in_keyboardtranslation.translation.TranslationStage
import com.example.in_keyboardtranslation.tts.SpeechHelper
import com.example.in_keyboardtranslation.ui.components.LanguageSelectorBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TranslateScreen(
    preferences: AppPreferences,
    preferencesRepository: PreferencesRepository,
    historyRepository: HistoryRepository,
    translationEngine: TranslationEngine,
    speechHelper: SpeechHelper,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    onOpenSourcePicker: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isTranslating by remember { mutableStateOf(false) }
    var stageLabel by remember { mutableStateOf<String?>(null) }
    var outcome by remember { mutableStateOf<TranslationOutcome?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var savedRecordId by remember { mutableStateOf<String?>(null) }
    var isCurrentSaved by remember { mutableStateOf(false) }

    suspend fun runTranslation(saveToHistory: Boolean) {
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            outcome = null
            errorMessage = null
            stageLabel = null
            isTranslating = false
            return
        }
        isTranslating = true
        errorMessage = null
        stageLabel = "Translating..."

        val result = translationEngine.translate(
            text = clean,
            sourceCode = preferences.sourceLanguageCode,
            targetCode = preferences.targetLanguageCode,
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
        stageLabel = null
        result.onSuccess { res ->
            outcome = res
            errorMessage = null
            if (saveToHistory) {
                val record = historyRepository.addRecord(
                    sourceText = clean,
                    translatedText = res.translatedText,
                    sourceLangCode = res.effectiveSourceCode,
                    targetLangCode = res.effectiveTargetCode,
                    fromKeyboardPopup = false
                )
                savedRecordId = record.id
                isCurrentSaved = record.isFavorite
            }
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: "Translation failed. Check internet for first-time model download."
        }
    }

    LaunchedEffect(
        inputText,
        preferences.sourceLanguageCode,
        preferences.targetLanguageCode,
        preferences.autoTranslateInApp
    ) {
        if (inputText.isBlank()) {
            outcome = null
            errorMessage = null
            savedRecordId = null
            isCurrentSaved = false
            return@LaunchedEffect
        }
        if (preferences.autoTranslateInApp) {
            delay(450)
            runTranslation(saveToHistory = false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var imeStatusTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatusTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val (isImeEnabled, isImeActive) = remember(imeStatusTick) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == context.packageName }
        val activeId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        enabled to (activeId?.startsWith(context.packageName) == true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isImeActive) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isImeActive -> "Translate Keyboard Active"
                            isImeEnabled -> "Keyboard Enabled — Ready to Switch"
                            else -> "Enable Translate Keyboard"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isImeActive -> "Type in any app (Meituan, Taobao, etc.) and tap Translate → Replace."
                            isImeEnabled -> "Tap Switch to use it inside Meituan, Taobao & other apps."
                            else -> "Turn on In-Keyboard Translate to replace text in any input box."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when {
                    !isImeEnabled -> {
                        Button(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Enable")
                        }
                    }
                    !isImeActive -> {
                        FilledTonalButton(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showInputMethodPicker()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Switch")
                        }
                    }
                }
            }
        }
        LanguageSelectorBar(
            sourceCode = preferences.sourceLanguageCode,
            targetCode = preferences.targetLanguageCode,
            detectedSourceCode = outcome?.takeIf { it.wasAutoDetected }?.effectiveSourceCode,
            onSelectSource = onOpenSourcePicker,
            onSelectTarget = onOpenTargetPicker,
            onSwap = {
                val currentTranslated = outcome?.translatedText
                preferencesRepository.swapLanguages(outcome?.effectiveSourceCode)
                if (!currentTranslated.isNullOrBlank()) {
                    onInputTextChange(currentTranslated)
                }
            }
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(preferences.recentTargetLanguages, key = { it }) { code ->
                val item = SupportedLanguages.findByCode(code)
                val selected = code == preferences.targetLanguageCode
                FilterChip(
                    selected = selected,
                    onClick = { preferencesRepository.setTargetLanguage(code) },
                    label = {
                        Text("${item.flagEmoji} ${item.displayName}")
                    }
                )
            }
        }

        // Input Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val sourceItem = SupportedLanguages.findByCode(preferences.sourceLanguageCode)
                    val headerText = if (
                        preferences.sourceLanguageCode == SupportedLanguages.AUTO_DETECT_CODE &&
                        outcome?.wasAutoDetected == true
                    ) {
                        val det = SupportedLanguages.findByCode(outcome!!.effectiveSourceCode)
                        "Detected: ${det.flagEmoji} ${det.displayName}"
                    } else {
                        "${sourceItem.flagEmoji} ${sourceItem.displayName}"
                    }

                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (inputText.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val speakCode = outcome?.effectiveSourceCode
                                        ?: preferences.sourceLanguageCode.takeIf {
                                            it != SupportedLanguages.AUTO_DETECT_CODE
                                        }
                                        ?: "en"
                                    speechHelper.speak(inputText, speakCode)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Speak source text",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onInputTextChange("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = "Clear text",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clipText = clipboard.primaryClip
                                        ?.takeIf { it.itemCount > 0 }
                                        ?.getItemAt(0)
                                        ?.coerceToText(context)
                                        ?.toString()
                                    if (!clipText.isNullOrBlank()) {
                                        onInputTextChange(clipText)
                                    } else {
                                        onShowMessage("Clipboard is empty")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste")
                            }
                        }
                    }
                }

                TextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    placeholder = {
                        Text(
                            "Enter text to translate...",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp, max = 200.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${inputText.length} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { scope.launch { runTranslation(saveToHistory = true) } },
                        enabled = inputText.isNotBlank() && !isTranslating,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Translate")
                    }
                }
            }
        }

        // Output Card
        AnimatedVisibility(visible = isTranslating || outcome != null || errorMessage != null) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val effectiveTarget = outcome?.effectiveTargetCode ?: preferences.targetLanguageCode
                    val targetItem = SupportedLanguages.findByCode(effectiveTarget)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${targetItem.flagEmoji} ${targetItem.displayName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (outcome?.usedFallbackTarget == true) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Auto-switched",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (outcome != null && !isTranslating) {
                            IconButton(
                                onClick = {
                                    val rec = savedRecordId
                                    if (rec == null) {
                                        val created = historyRepository.addRecord(
                                            sourceText = inputText,
                                            translatedText = outcome!!.translatedText,
                                            sourceLangCode = outcome!!.effectiveSourceCode,
                                            targetLangCode = outcome!!.effectiveTargetCode,
                                            fromKeyboardPopup = false
                                        )
                                        historyRepository.toggleFavorite(created.id)
                                        savedRecordId = created.id
                                        isCurrentSaved = true
                                    } else {
                                        historyRepository.toggleFavorite(rec)
                                        isCurrentSaved = !isCurrentSaved
                                    }
                                    onShowMessage(
                                        if (isCurrentSaved) "Saved to phrasebook" else "Removed from saved"
                                    )
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCurrentSaved) {
                                        Icons.Rounded.Bookmark
                                    } else {
                                        Icons.Rounded.BookmarkBorder
                                    },
                                    contentDescription = "Save translation",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isTranslating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stageLabel ?: "Translating...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { scope.launch { runTranslation(saveToHistory = true) } }
                        ) {
                            Text("Retry")
                        }
                    } else if (outcome != null) {
                        SelectionContainer {
                            Text(
                                text = outcome!!.translatedText,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText("Translation", outcome!!.translatedText)
                                    )
                                    val rec = historyRepository.addRecord(
                                        sourceText = inputText,
                                        translatedText = outcome!!.translatedText,
                                        sourceLangCode = outcome!!.effectiveSourceCode,
                                        targetLangCode = outcome!!.effectiveTargetCode,
                                        fromKeyboardPopup = false
                                    )
                                    savedRecordId = rec.id
                                    onShowMessage("Copied to clipboard")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }

                            FilledTonalButton(
                                onClick = {
                                    speechHelper.speak(
                                        outcome!!.translatedText,
                                        outcome!!.effectiveTargetCode
                                    )
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Speak translation",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Speak")
                            }

                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, outcome!!.translatedText)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share translation")
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share translation")
                            }
                        }
                    }
                }
            }
        }

        // Interactive Playground Card for In-Keyboard Selection Translate (Copy / Replace)
        AnimatedVisibility(visible = preferences.showPlaygroundCard) {
            OutlinedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "In-Keyboard Quick Replace",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { preferencesRepository.setShowPlaygroundCard(false) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Hide")
                        }
                    }
                    Text(
                        text = "Long-press a word below (or in any app), tap \"Translate\" (or ⋮ → Translate), and choose Copy or Replace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val textColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
                    val hintColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        ),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                EditText(ctx).apply {
                                    setText("Hello friend! Highlight any word here and tap Translate to test Replace.")
                                    hint = "Type or select text here"
                                    background = null
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                                    setTextColor(textColorArgb)
                                    setHintTextColor(hintColorArgb)
                                    gravity = Gravity.TOP or Gravity.START
                                    minLines = 2
                                    maxLines = 5
                                    setPadding(36, 28, 36, 28)
                                }
                            },
                            update = { editText ->
                                editText.setTextColor(textColorArgb)
                                editText.setHintTextColor(hintColorArgb)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
