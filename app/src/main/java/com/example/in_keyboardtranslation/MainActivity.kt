package com.example.in_keyboardtranslation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.in_keyboardtranslation.tts.SpeechHelper
import com.example.in_keyboardtranslation.ui.components.LanguagePickerSheet
import com.example.in_keyboardtranslation.ui.screens.HistoryScreen
import com.example.in_keyboardtranslation.ui.screens.LanguagesAndSettingsScreen
import com.example.in_keyboardtranslation.ui.screens.TranslateScreen
import com.example.in_keyboardtranslation.ui.theme.InkeyboardTranslationTheme
import kotlinx.coroutines.launch

private enum class AppTab(
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    TRANSLATE("Translate", "In-Keyboard Translate", Icons.Rounded.Translate),
    HISTORY("Saved", "History & Phrasebook", Icons.Rounded.Bookmark),
    LANGUAGES("Languages", "Languages & Settings", Icons.Rounded.Language)
}

private enum class MainPickerMode {
    SOURCE,
    TARGET,
    FALLBACK_TARGET
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TranslationApp

        setContent {
            InkeyboardTranslationTheme {
                MainAppScaffold(app = app)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppScaffold(app: TranslationApp) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by app.preferencesRepository.preferences.collectAsState()
    val historyRecords by app.historyRepository.records.collectAsState()
    val downloadedLanguages by app.translationEngine.downloadedLanguages.collectAsState()
    val downloadingLanguages by app.translationEngine.downloadingLanguages.collectAsState()

    val speechHelper = remember { SpeechHelper(context) }
    DisposableEffect(Unit) {
        onDispose { speechHelper.shutdown() }
    }

    LaunchedEffect(Unit) {
        app.translationEngine.refreshDownloadedModels()
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TRANSLATE) }
    var inputText by rememberSaveable { mutableStateOf("") }
    var pickerMode by remember { mutableStateOf<MainPickerMode?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_app_logo),
                            contentDescription = "App logo",
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = currentTab.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            AppTab.TRANSLATE -> {
                TranslateScreen(
                    preferences = preferences,
                    preferencesRepository = app.preferencesRepository,
                    historyRepository = app.historyRepository,
                    translationEngine = app.translationEngine,
                    speechHelper = speechHelper,
                    inputText = inputText,
                    onInputTextChange = { inputText = it },
                    onOpenSourcePicker = { pickerMode = MainPickerMode.SOURCE },
                    onOpenTargetPicker = { pickerMode = MainPickerMode.TARGET },
                    onShowMessage = ::showMessage,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppTab.HISTORY -> {
                HistoryScreen(
                    records = historyRecords,
                    historyRepository = app.historyRepository,
                    speechHelper = speechHelper,
                    onReuseTranslation = { record ->
                        app.preferencesRepository.setSourceLanguage(record.sourceLangCode)
                        app.preferencesRepository.setTargetLanguage(record.targetLangCode)
                        inputText = record.sourceText
                        currentTab = AppTab.TRANSLATE
                    },
                    onShowMessage = ::showMessage,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            AppTab.LANGUAGES -> {
                LanguagesAndSettingsScreen(
                    preferences = preferences,
                    preferencesRepository = app.preferencesRepository,
                    translationEngine = app.translationEngine,
                    downloadedLanguages = downloadedLanguages,
                    downloadingLanguages = downloadingLanguages,
                    onPickDefaultTarget = { pickerMode = MainPickerMode.TARGET },
                    onPickFallbackTarget = { pickerMode = MainPickerMode.FALLBACK_TARGET },
                    onShowMessage = ::showMessage,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }

    pickerMode?.let { mode ->
        val (title, selectedCode, allowAuto) = when (mode) {
            MainPickerMode.SOURCE -> Triple("Translate from", preferences.sourceLanguageCode, true)
            MainPickerMode.TARGET -> Triple("Translate to", preferences.targetLanguageCode, false)
            MainPickerMode.FALLBACK_TARGET -> Triple(
                "Fallback target language",
                preferences.fallbackTargetLanguageCode,
                false
            )
        }
        LanguagePickerSheet(
            title = title,
            selectedCode = selectedCode,
            allowAutoDetect = allowAuto,
            downloadedLanguages = downloadedLanguages,
            onSelect = { item ->
                when (mode) {
                    MainPickerMode.SOURCE -> app.preferencesRepository.setSourceLanguage(item.code)
                    MainPickerMode.TARGET -> app.preferencesRepository.setTargetLanguage(item.code)
                    MainPickerMode.FALLBACK_TARGET -> app.preferencesRepository.setFallbackTargetLanguage(item.code)
                }
            },
            onDismiss = { pickerMode = null }
        )
    }
}
