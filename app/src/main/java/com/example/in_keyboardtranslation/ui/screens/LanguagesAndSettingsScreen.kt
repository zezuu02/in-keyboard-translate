package com.example.in_keyboardtranslation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.in_keyboardtranslation.data.AppPreferences
import com.example.in_keyboardtranslation.data.PreferencesRepository
import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.example.in_keyboardtranslation.translation.TranslationEngine
import kotlinx.coroutines.launch

@Composable
fun LanguagesAndSettingsScreen(
    preferences: AppPreferences,
    preferencesRepository: PreferencesRepository,
    translationEngine: TranslationEngine,
    downloadedLanguages: Set<String>,
    downloadingLanguages: Set<String>,
    onPickDefaultTarget: () -> Unit,
    onPickFallbackTarget: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var showCloudSetup by remember { mutableStateOf(false) }

    if (showCloudSetup) {
        var apiKey by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCloudSetup = false },
            title = { Text("Nepali cloud translation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Translations involving Nepali send text to Google Cloud, including live " +
                            "keyboard previews after you pause typing. Internet access and a Google " +
                            "Cloud API key with Cloud Translation enabled are required. Usage may incur charges."
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Google Cloud API key") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = apiKey.isNotBlank(),
                    onClick = {
                        preferencesRepository.setNepaliCloudApiKey(apiKey)
                        showCloudSetup = false
                    }
                ) { Text("Enable cloud translation") }
            },
            dismissButton = {
                TextButton(onClick = { showCloudSetup = false }) { Text("Cancel") }
            }
        )
    }

    LaunchedEffect(Unit) {
        translationEngine.refreshDownloadedModels()
    }

    val filteredLanguages = remember(searchQuery, downloadedLanguages) {
        val q = searchQuery.trim().lowercase()
        val list = SupportedLanguages.allTargetLanguages.filter {
            it.code in SupportedLanguages.offlineLanguageCodes &&
                (q.isEmpty() || it.displayName.lowercase().contains(q) ||
                    it.nativeName.lowercase().contains(q) ||
                    it.code.lowercase().contains(q))
        }
        list.sortedByDescending { it.code in downloadedLanguages }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Popup & App Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val targetLang = SupportedLanguages.findByCode(preferences.targetLanguageCode)
                    SettingActionRow(
                        title = "Default target language",
                        subtitle = "${targetLang.flagEmoji} ${targetLang.displayName} (${targetLang.nativeName})",
                        onClick = onPickDefaultTarget
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    val fallbackLang = SupportedLanguages.findByCode(preferences.fallbackTargetLanguageCode)
                    SettingActionRow(
                        title = "Fallback language (when already in target)",
                        subtitle = "${fallbackLang.flagEmoji} ${fallbackLang.displayName}",
                        onClick = onPickFallbackTarget
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingSwitchRow(
                        title = "Also copy when replacing",
                        subtitle = "Keep a copy in clipboard after tapping Replace",
                        checked = preferences.copyAlsoWhenReplacing,
                        onCheckedChange = { preferencesRepository.setCopyAlsoWhenReplacing(it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingSwitchRow(
                        title = "Auto-translate while typing",
                        subtitle = "Translate automatically in the main screen",
                        checked = preferences.autoTranslateInApp,
                        onCheckedChange = { preferencesRepository.setAutoTranslateInApp(it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingSwitchRow(
                        title = "Wi-Fi only model downloads",
                        subtitle = "Avoid cellular data when downloading ~30 MB packs",
                        checked = preferences.wifiOnlyDownload,
                        onCheckedChange = { preferencesRepository.setWifiOnlyDownload(it) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingSwitchRow(
                        title = "Nepali cloud translation",
                        subtitle = "Uses Google Cloud for translations involving Nepali",
                        checked = preferences.nepaliCloudEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) showCloudSetup = true
                            else preferencesRepository.setNepaliCloudApiKey(null)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingSwitchRow(
                        title = "Show quick replace playground",
                        subtitle = "Display sample selection field on Translate tab",
                        checked = preferences.showPlaygroundCard,
                        onCheckedChange = { preferencesRepository.setShowPlaygroundCard(it) }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Offline Language Packs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${downloadedLanguages.size} of ${SupportedLanguages.offlineLanguageCodes.size} ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search offline language packs...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredLanguages, key = { it.code }) { item ->
            val isDownloaded = item.code in downloadedLanguages
            val isDownloading = item.code in downloadingLanguages

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.flagEmoji,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isDownloaded) {
                                "${item.nativeName} • Offline ready"
                            } else {
                                "${item.nativeName} • ~30 MB"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDownloaded) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    when {
                        isDownloading -> {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                        isDownloaded -> {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = "Downloaded",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        translationEngine.deleteLanguageModel(item.code)
                                            .onSuccess { onShowMessage("Removed ${item.displayName} pack") }
                                            .onFailure { onShowMessage("Could not remove ${item.displayName}") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${item.displayName} model"
                                )
                            }
                        }
                        else -> {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        onShowMessage("Downloading ${item.displayName}...")
                                        translationEngine.downloadLanguageModel(
                                            languageCode = item.code,
                                            wifiOnly = preferences.wifiOnlyDownload
                                        ).onSuccess {
                                            onShowMessage("${item.displayName} is ready offline")
                                        }.onFailure { err ->
                                            onShowMessage(
                                                err.localizedMessage ?: "Download failed for ${item.displayName}"
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = "Download ${item.displayName} model",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
