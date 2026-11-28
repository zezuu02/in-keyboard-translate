package com.example.in_keyboardtranslation.ime

import android.view.HapticFeedbackConstants
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.in_keyboardtranslation.data.SupportedLanguages
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

enum class ShiftMode {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class KeyboardPickerMode {
    SOURCE,
    TARGET
}

enum class KeyboardPanel {
    LETTERS,
    SYMBOLS,
    EMOJI,
    CLIPBOARD
}

@Immutable
private data class GboardColors(
    val background: Color,
    val keyFill: Color,
    val keyPressed: Color,
    val specialKeyFill: Color,
    val actionFill: Color,
    val actionContent: Color,
    val keyText: Color,
    val secondaryText: Color,
    val pillFill: Color,
    val divider: Color
)

@Composable
private fun rememberGboardColors(): GboardColors {
    val dark = isSystemInDarkTheme()
    return remember(dark) {
        if (dark) {
            GboardColors(
                background = Color(0xFF1B1C1E),
                keyFill = Color(0xFF333538),
                keyPressed = Color(0xFF4A4D52),
                specialKeyFill = Color(0xFF25272A),
                actionFill = Color(0xFF4E8DF5),
                actionContent = Color(0xFFFFFFFF),
                keyText = Color(0xFFE8EAED),
                secondaryText = Color(0xFF9AA0A6),
                pillFill = Color(0xFF282A2E),
                divider = Color(0xFF2F3136)
            )
        } else {
            GboardColors(
                background = Color(0xFFECEFF4),
                keyFill = Color(0xFFFFFFFF),
                keyPressed = Color(0xFFD5DCE6),
                specialKeyFill = Color(0xFFD8DEE7),
                actionFill = Color(0xFF1A73E8),
                actionContent = Color(0xFFFFFFFF),
                keyText = Color(0xFF1F1F1F),
                secondaryText = Color(0xFF5F6368),
                pillFill = Color(0xFFE0E5EC),
                divider = Color(0xFFD0D6DF)
            )
        }
    }
}

data class KeyboardUiState(
    val sourceLanguageCode: String = SupportedLanguages.AUTO_DETECT_CODE,
    val targetLanguageCode: String = "zh",
    val recentTargetLanguages: List<String> = emptyList(),
    val recentEmojis: List<String> = EmojiCatalog.defaultRecents,
    val clipboardPreview: String = "",
    val detectedSourceCode: String? = null,
    val sourceInputPreview: String = "",
    val translatedPreview: String = "",
    val isTranslating: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pickerMode: KeyboardPickerMode? = null,
    val activePanel: KeyboardPanel = KeyboardPanel.LETTERS,
    val translationAllowed: Boolean = false,
    val imeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
)

@Composable
fun TranslateKeyboardView(
    state: KeyboardUiState,
    onKeyInput: (String) -> Unit,
    onEmojiInput: (String) -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onActionKey: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    onShowKeyboardPicker: () -> Unit,
    onReplaceWithTranslation: () -> Unit,
    onCopyTranslation: () -> Unit,
    onPasteClipboard: (translateFirst: Boolean) -> Unit,
    onSwapLanguages: () -> Unit,
    onOpenLanguagePicker: (KeyboardPickerMode?) -> Unit,
    onSelectLanguage: (KeyboardPickerMode, String) -> Unit,
    onSwitchPanel: (KeyboardPanel) -> Unit
) {
    val colors = rememberGboardColors()
    var shiftMode by remember { mutableStateOf(ShiftMode.OFF) }
    var lastShiftTapMillis by remember { mutableLongStateOf(0L) }
    var showQuickLanguageRow by remember { mutableStateOf(false) }

    val view = LocalView.current
    fun hapticTap() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    Surface(
        color = colors.background,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            if (state.pickerMode != null) {
                InKeyboardLanguagePicker(
                    mode = state.pickerMode,
                    selectedCode = if (state.pickerMode == KeyboardPickerMode.SOURCE) {
                        state.sourceLanguageCode
                    } else {
                        state.targetLanguageCode
                    },
                    colors = colors,
                    onSelect = { code ->
                        hapticTap()
                        showQuickLanguageRow = false
                        onSelectLanguage(state.pickerMode, code)
                    },
                    onClose = { onOpenLanguagePicker(null) }
                )
            } else {
                when (state.activePanel) {
                    KeyboardPanel.EMOJI -> {
                        // Gboard Emoji Panel (translation detection is completely paused here)
                        GboardEmojiPanel(
                            recentEmojis = state.recentEmojis,
                            colors = colors,
                            onEmojiSelected = { emoji ->
                                hapticTap()
                                onEmojiInput(emoji)
                            },
                            onBackspace = {
                                hapticTap()
                                onBackspace()
                            },
                            onBackToLetters = {
                                hapticTap()
                                onSwitchPanel(KeyboardPanel.LETTERS)
                            }
                        )
                    }
                    KeyboardPanel.CLIPBOARD -> {
                        ClipboardPanel(
                            clipboardText = state.clipboardPreview,
                            targetLanguageCode = state.targetLanguageCode,
                            colors = colors,
                            onPasteRaw = {
                                hapticTap()
                                onPasteClipboard(false)
                            },
                            onTranslateAndPaste = {
                                hapticTap()
                                onPasteClipboard(true)
                            },
                            onClose = {
                                hapticTap()
                                onSwitchPanel(KeyboardPanel.LETTERS)
                            }
                        )
                    }
                    KeyboardPanel.SYMBOLS,
                    KeyboardPanel.LETTERS -> {
                        if (state.translationAllowed && showQuickLanguageRow) {
                            QuickLanguageSelectTopBar(
                                state = state,
                                colors = colors,
                                onSwapLanguages = {
                                    hapticTap()
                                    onSwapLanguages()
                                },
                                onSelectSource = {
                                    hapticTap()
                                    onOpenLanguagePicker(KeyboardPickerMode.SOURCE)
                                },
                                onSelectTarget = { code ->
                                    hapticTap()
                                    showQuickLanguageRow = false
                                    onSelectLanguage(KeyboardPickerMode.TARGET, code)
                                },
                                onOpenAllLanguages = {
                                    hapticTap()
                                    onOpenLanguagePicker(KeyboardPickerMode.TARGET)
                                },
                                onClose = { showQuickLanguageRow = false }
                            )
                        } else if (state.translationAllowed) {
                            TranslateReplaceBar(
                                state = state,
                                colors = colors,
                                onToggleLanguageStrip = {
                                    hapticTap()
                                    showQuickLanguageRow = true
                                },
                                onReplace = {
                                    hapticTap()
                                    onReplaceWithTranslation()
                                },
                                onCopy = {
                                    hapticTap()
                                    onCopyTranslation()
                                },
                                onOpenClipboard = {
                                    hapticTap()
                                    onSwitchPanel(KeyboardPanel.CLIPBOARD)
                                },
                                onSwitchKeyboard = {
                                    hapticTap()
                                    onSwitchKeyboard()
                                }
                            )
                        }

                        if (state.activePanel == KeyboardPanel.SYMBOLS) {
                            GboardSymbolsKeyGrid(
                                colors = colors,
                                imeAction = state.imeAction,
                                onKey = { ch ->
                                    hapticTap()
                                    onKeyInput(ch)
                                },
                                onBackspace = {
                                    hapticTap()
                                    onBackspace()
                                },
                                onSwitchToLetters = {
                                    hapticTap()
                                    onSwitchPanel(KeyboardPanel.LETTERS)
                                },
                                onOpenEmoji = {
                                    hapticTap()
                                    showQuickLanguageRow = false
                                    onSwitchPanel(KeyboardPanel.EMOJI)
                                },
                                onShowKeyboardPicker = onShowKeyboardPicker,
                                onSpace = {
                                    hapticTap()
                                    onSpace()
                                },
                                onAction = {
                                    hapticTap()
                                    onActionKey()
                                }
                            )
                        } else {
                            GboardQwertyKeyGrid(
                                colors = colors,
                                shiftMode = shiftMode,
                                imeAction = state.imeAction,
                                spaceLabel = SupportedLanguages.findByCode(state.targetLanguageCode).displayName,
                                onKey = { ch ->
                                    hapticTap()
                                    val out = if (shiftMode != ShiftMode.OFF) ch.uppercase() else ch
                                    onKeyInput(out)
                                    if (shiftMode == ShiftMode.ONCE) {
                                        shiftMode = ShiftMode.OFF
                                    }
                                },
                                onNumberKey = { digit ->
                                    hapticTap()
                                    onKeyInput(digit)
                                },
                                onShift = {
                                    hapticTap()
                                    val now = System.currentTimeMillis()
                                    shiftMode = when {
                                        shiftMode == ShiftMode.CAPS_LOCK -> ShiftMode.OFF
                                        now - lastShiftTapMillis < 350L -> ShiftMode.CAPS_LOCK
                                        shiftMode == ShiftMode.ONCE -> ShiftMode.OFF
                                        else -> ShiftMode.ONCE
                                    }
                                    lastShiftTapMillis = now
                                },
                                onBackspace = {
                                    hapticTap()
                                    onBackspace()
                                },
                                onSwitchToSymbols = {
                                    hapticTap()
                                    onSwitchPanel(KeyboardPanel.SYMBOLS)
                                },
                                onOpenEmoji = {
                                    hapticTap()
                                    showQuickLanguageRow = false
                                    onSwitchPanel(KeyboardPanel.EMOJI)
                                },
                                onShowKeyboardPicker = onShowKeyboardPicker,
                                onSpace = {
                                    hapticTap()
                                    onSpace()
                                },
                                onAction = {
                                    hapticTap()
                                    onActionKey()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslateReplaceBar(
    state: KeyboardUiState,
    colors: GboardColors,
    onToggleLanguageStrip: () -> Unit,
    onReplace: () -> Unit,
    onCopy: () -> Unit,
    onOpenClipboard: () -> Unit,
    onSwitchKeyboard: () -> Unit
) {
    val targetItem = SupportedLanguages.findByCode(state.targetLanguageCode)
    val sourceItem = SupportedLanguages.findByCode(state.sourceLanguageCode)

    Surface(
        color = colors.specialKeyFill,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Language selector
            Surface(
                onClick = onToggleLanguageStrip,
                shape = RoundedCornerShape(16.dp),
                color = colors.keyFill
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val srcFlag = if (state.sourceLanguageCode == SupportedLanguages.AUTO_DETECT_CODE) "✨" else sourceItem.flagEmoji
                    Text(text = "$srcFlag ➔ ${targetItem.flagEmoji}", fontSize = 13.sp, color = colors.keyText)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = targetItem.code.uppercase(),
                        color = colors.keyText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Change language",
                        tint = colors.keyText.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Live translation preview box
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        enabled = state.translatedPreview.isNotBlank() && !state.isTranslating,
                        onClick = onReplace
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                when {
                    state.isTranslating -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.keyText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.statusMessage ?: "Translating...",
                                color = colors.keyText.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    state.errorMessage != null -> {
                        Text(
                            text = state.errorMessage,
                            color = colors.keyText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    state.translatedPreview.isNotBlank() -> {
                        Text(
                            text = state.translatedPreview,
                            color = colors.keyText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = colors.keyText.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Translate & Replace → ${targetItem.displayName}",
                                color = colors.keyText.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (state.translatedPreview.isNotBlank() && !state.isTranslating) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy",
                        tint = colors.keyText,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Button(
                    onClick = onReplace,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionFill,
                        contentColor = colors.actionContent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FindReplace,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "REPLACE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenClipboard,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Clipboard",
                        tint = colors.keyText.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onSwitchKeyboard,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Switch keyboard",
                        tint = colors.keyText.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLanguageSelectTopBar(
    state: KeyboardUiState,
    colors: GboardColors,
    onSwapLanguages: () -> Unit,
    onSelectSource: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onOpenAllLanguages: () -> Unit,
    onClose: () -> Unit
) {
    val srcItem = SupportedLanguages.findByCode(state.sourceLanguageCode)
    val chipLanguages = remember(state.recentTargetLanguages, state.targetLanguageCode) {
        (listOf(state.targetLanguageCode) + state.recentTargetLanguages).distinct()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            onClick = onSelectSource,
            shape = RoundedCornerShape(12.dp),
            color = colors.pillFill
        ) {
            Text(
                text = if (state.sourceLanguageCode == SupportedLanguages.AUTO_DETECT_CODE) {
                    "✨"
                } else {
                    srcItem.flagEmoji
                },
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }

        IconButton(
            onClick = onSwapLanguages,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = "Swap",
                tint = colors.keyText,
                modifier = Modifier.size(18.dp)
            )
        }

        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(chipLanguages, key = { it }) { code ->
                val item = SupportedLanguages.findByCode(code)
                FilterChip(
                    selected = code == state.targetLanguageCode,
                    onClick = { onSelectTarget(code) },
                    label = {
                        Text(
                            text = "${item.flagEmoji} ${item.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.height(30.dp)
                )
            }
        }

        Surface(
            onClick = onOpenAllLanguages,
            shape = RoundedCornerShape(12.dp),
            color = colors.actionFill
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "All languages",
                    tint = colors.actionContent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "All",
                    color = colors.actionContent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Done",
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun GboardEmojiPanel(
    recentEmojis: List<String>,
    colors: GboardColors,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToLetters: () -> Unit
) {
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var searchQuery by remember { mutableStateOf("") }

    val displayedEmojis = remember(selectedCategoryId, recentEmojis, searchQuery) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery)
        } else if (selectedCategoryId == "recent") {
            recentEmojis
        } else {
            EmojiCatalog.categories.find { it.id == selectedCategoryId }
                ?.emojis
                ?.map { it.char }
                .orEmpty()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(315.dp)
    ) {
        // Gboard-style Search Emojis Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.pillFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search emojis",
                                color = colors.secondaryText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.keyText,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(colors.actionFill),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dense Gboard-style Emoji Grid (8 Columns, large touch targets)
        if (displayedEmojis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching emojis",
                    color = colors.secondaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayedEmojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEmojiSelected(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 28.sp
                        )
                    }
                }
            }
        }

        // Gboard Bottom Emoji Navigation Strip: [ABC] | [🕒 😀 🐻 🍔 ⚽ 🚗 💡] | [⌫]
        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onBackToLetters)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    color = colors.keyText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GboardCategoryIcon(
                    icon = "🕒",
                    selected = selectedCategoryId == "recent" && searchQuery.isEmpty(),
                    colors = colors,
                    onClick = {
                        searchQuery = ""
                        selectedCategoryId = "recent"
                    }
                )
                EmojiCatalog.categories.forEach { cat ->
                    GboardCategoryIcon(
                        icon = cat.icon,
                        selected = selectedCategoryId == cat.id && searchQuery.isEmpty(),
                        colors = colors,
                        onClick = {
                            searchQuery = ""
                            selectedCategoryId = cat.id
                        }
                    )
                }
            }

            RepeatableBackspaceKey(
                colors = colors,
                heightDp = 40,
                transparentBackground = true,
                onBackspace = onBackspace,
                modifier = Modifier.width(46.dp)
            )
        }
    }
}

@Composable
private fun GboardCategoryIcon(
    icon: String,
    selected: Boolean,
    colors: GboardColors,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) colors.keyFill else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun ClipboardPanel(
    clipboardText: String,
    targetLanguageCode: String,
    colors: GboardColors,
    onPasteRaw: () -> Unit,
    onTranslateAndPaste: () -> Unit,
    onClose: () -> Unit
) {
    val targetName = SupportedLanguages.findByCode(targetLanguageCode).displayName

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(292.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Clipboard",
                color = colors.keyText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Keyboard")
            }
        }

        if (clipboardText.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nothing copied to clipboard yet.",
                    color = colors.secondaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.keyFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text(
                    text = clipboardText,
                    color = colors.keyText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPasteRaw,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paste")
                }

                Button(
                    onClick = onTranslateAndPaste,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.actionFill,
                        contentColor = colors.actionContent
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Translate → $targetName", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun InKeyboardLanguagePicker(
    mode: KeyboardPickerMode,
    selectedCode: String,
    colors: GboardColors,
    onSelect: (String) -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val languages = remember(mode, searchQuery) {
        val base = if (mode == KeyboardPickerMode.SOURCE) {
            listOf(SupportedLanguages.autoDetectItem) + SupportedLanguages.allTargetLanguages
        } else {
            SupportedLanguages.allTargetLanguages
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base else base.filter {
            it.displayName.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(315.dp)
            .padding(horizontal = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (mode == KeyboardPickerMode.SOURCE) {
                    "Translate from"
                } else {
                    "Translate to (${SupportedLanguages.allTargetLanguages.size} languages)"
                },
                color = colors.keyText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onClose) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Keyboard")
            }
        }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search language...", style = MaterialTheme.typography.bodySmall) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        )
        HorizontalDivider(color = colors.divider)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(languages, key = { it.code }) { item ->
                val isSelected = item.code == selectedCode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(item.code) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.flagEmoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (item.code == SupportedLanguages.NEPALI_CODE) {
                            "${item.displayName} (${item.nativeName}) · Cloud"
                        } else {
                            "${item.displayName} (${item.nativeName})"
                        },
                        color = colors.keyText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.actionFill,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GboardQwertyKeyGrid(
    colors: GboardColors,
    shiftMode: ShiftMode,
    imeAction: Int,
    spaceLabel: String,
    onKey: (String) -> Unit,
    onNumberKey: (String) -> Unit,
    onShift: () -> Unit,
    onBackspace: () -> Unit,
    onSwitchToSymbols: () -> Unit,
    onOpenEmoji: () -> Unit,
    onShowKeyboardPicker: () -> Unit,
    onSpace: () -> Unit,
    onAction: () -> Unit
) {
    val numberRow = remember { listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0") }
    val row1 = remember { listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p") }
    val row2 = remember { listOf("a", "s", "d", "f", "g", "h", "j", "k", "l") }
    val row3 = remember { listOf("z", "x", "c", "v", "b", "n", "m") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top Number Row (tall & clear like Gboard)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            numberRow.forEach { digit ->
                GboardCharacterKey(
                    label = digit,
                    colors = colors,
                    heightDp = 52,
                    fontSizeSp = 20,
                    onClick = { onNumberKey(digit) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { key ->
                val label = if (shiftMode != ShiftMode.OFF) key.uppercase() else key
                GboardCharacterKey(
                    label = label,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 24,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { key ->
                val label = if (shiftMode != ShiftMode.OFF) key.uppercase() else key
                GboardCharacterKey(
                    label = label,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 24,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GboardModifierIconKey(
                icon = if (shiftMode == ShiftMode.CAPS_LOCK) {
                    Icons.Rounded.KeyboardCapslock
                } else {
                    Icons.Rounded.ArrowUpward
                },
                contentDescription = "Shift",
                colors = colors,
                highlighted = shiftMode != ShiftMode.OFF,
                heightDp = 56,
                onClick = onShift,
                modifier = Modifier.weight(1.45f)
            )

            row3.forEach { key ->
                val label = if (shiftMode != ShiftMode.OFF) key.uppercase() else key
                GboardCharacterKey(
                    label = label,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 24,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }

            RepeatableBackspaceKey(
                colors = colors,
                heightDp = 56,
                onBackspace = onBackspace,
                modifier = Modifier.weight(1.45f)
            )
        }

        // Row 4: Exact Gboard bottom row (?123, comma, Emoji, Spacebar, period, Action pill)
        GboardBottomRow(
            modeLabel = "?123",
            spaceLabel = spaceLabel,
            imeAction = imeAction,
            colors = colors,
            onModeToggle = onSwitchToSymbols,
            onComma = { onKey(",") },
            onOpenEmoji = onOpenEmoji,
            onShowKeyboardPicker = onShowKeyboardPicker,
            onSpace = onSpace,
            onPeriod = { onKey(".") },
            onAction = onAction
        )
    }
}

@Composable
private fun GboardSymbolsKeyGrid(
    colors: GboardColors,
    imeAction: Int,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onSwitchToLetters: () -> Unit,
    onOpenEmoji: () -> Unit,
    onShowKeyboardPicker: () -> Unit,
    onSpace: () -> Unit,
    onAction: () -> Unit
) {
    val row1 = remember { listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0") }
    val row2 = remember { listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/") }
    val row3 = remember { listOf("*", "\"", "'", ":", ";", "!", "?") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1.forEach { key ->
                GboardCharacterKey(
                    label = key,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 22,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2.forEach { key ->
                GboardCharacterKey(
                    label = key,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 22,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GboardCharacterKey(
                label = "=",
                colors = colors,
                heightDp = 56,
                fontSizeSp = 22,
                onClick = { onKey("=") },
                modifier = Modifier.weight(1.45f)
            )
            row3.forEach { key ->
                GboardCharacterKey(
                    label = key,
                    colors = colors,
                    heightDp = 56,
                    fontSizeSp = 22,
                    onClick = { onKey(key) },
                    modifier = Modifier.weight(1f)
                )
            }
            RepeatableBackspaceKey(
                colors = colors,
                heightDp = 56,
                onBackspace = onBackspace,
                modifier = Modifier.weight(1.45f)
            )
        }
        GboardBottomRow(
            modeLabel = "ABC",
            spaceLabel = "English",
            imeAction = imeAction,
            colors = colors,
            onModeToggle = onSwitchToLetters,
            onComma = { onKey(",") },
            onOpenEmoji = onOpenEmoji,
            onShowKeyboardPicker = onShowKeyboardPicker,
            onSpace = onSpace,
            onPeriod = { onKey(".") },
            onAction = onAction
        )
    }
}

@Composable
private fun GboardBottomRow(
    modeLabel: String,
    spaceLabel: String,
    imeAction: Int,
    colors: GboardColors,
    onModeToggle: () -> Unit,
    onComma: () -> Unit,
    onOpenEmoji: () -> Unit,
    onShowKeyboardPicker: () -> Unit,
    onSpace: () -> Unit,
    onPeriod: () -> Unit,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ?123 / ABC pill
        Surface(
            onClick = onModeToggle,
            shape = CircleShape,
            color = colors.specialKeyFill,
            modifier = Modifier
                .weight(1.35f)
                .height(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = modeLabel,
                    color = colors.keyText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Comma
        GboardCharacterKey(
            label = ",",
            colors = colors,
            heightDp = 54,
            fontSizeSp = 22,
            useSpecialFill = true,
            onClick = onComma,
            modifier = Modifier.weight(0.95f)
        )

        // Emoji key
        GboardModifierIconKey(
            icon = Icons.Rounded.EmojiEmotions,
            contentDescription = "Emojis",
            colors = colors,
            highlighted = false,
            heightDp = 54,
            onClick = onOpenEmoji,
            modifier = Modifier.weight(1.0f)
        )

        // Gboard Spacebar (long-press opens keyboard switcher)
        Box(
            modifier = Modifier
                .weight(3.8f)
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.keyFill)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onSpace() },
                        onLongPress = { onShowKeyboardPicker() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = spaceLabel,
                color = colors.secondaryText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Period
        GboardCharacterKey(
            label = ".",
            colors = colors,
            heightDp = 54,
            fontSizeSp = 22,
            useSpecialFill = true,
            onClick = onPeriod,
            modifier = Modifier.weight(0.95f)
        )

        // Blue Gboard Action Button (Arrow / Search / Send / Done)
        val actionIcon = when (imeAction) {
            EditorInfo.IME_ACTION_SEARCH -> Icons.Rounded.Search
            EditorInfo.IME_ACTION_SEND -> Icons.AutoMirrored.Rounded.Send
            EditorInfo.IME_ACTION_DONE -> Icons.Rounded.Check
            EditorInfo.IME_ACTION_NEXT,
            EditorInfo.IME_ACTION_GO -> Icons.AutoMirrored.Rounded.ArrowForward
            else -> Icons.AutoMirrored.Rounded.KeyboardReturn
        }
        Surface(
            onClick = onAction,
            shape = CircleShape,
            color = colors.actionFill,
            modifier = Modifier
                .weight(1.5f)
                .height(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = "Action",
                    tint = colors.actionContent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun GboardCharacterKey(
    label: String,
    colors: GboardColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 56,
    fontSizeSp: Int = 24,
    useSpecialFill: Boolean = false
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = when {
            pressed -> colors.keyPressed
            useSpecialFill -> colors.specialKeyFill
            else -> colors.keyFill
        },
        shadowElevation = if (pressed) 4.dp else 1.dp,
        modifier = modifier
            .height(heightDp.dp)
            .graphicsLayer {
                if (pressed) {
                    scaleX = 1.08f
                    scaleY = 1.08f
                    translationY = -10f
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnClick() },
                    onPress = {
                        pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                        }
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.keyText
            )
        }
    }
}

@Composable
private fun GboardModifierIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    colors: GboardColors,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 56
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) colors.actionFill else colors.specialKeyFill,
        shadowElevation = 1.dp,
        modifier = modifier.height(heightDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) colors.actionContent else colors.keyText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RepeatableBackspaceKey(
    colors: GboardColors,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 56,
    transparentBackground: Boolean = false
) {
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (transparentBackground) Color.Transparent else colors.specialKeyFill)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onBackspace()
                        val job = scope.launch {
                            delay(380.milliseconds)
                            while (true) {
                                onBackspace()
                                delay(55.milliseconds)
                            }
                        }
                        tryAwaitRelease()
                        job.cancel()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Backspace",
            tint = colors.keyText,
            modifier = Modifier.size(24.dp)
        )
    }
}
