package com.iliyabrook.dragoman.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iliyabrook.dragoman.BuildConfig
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.data.AppSettings
import com.iliyabrook.dragoman.data.ModelStatus
import com.iliyabrook.dragoman.share.ShareUtils
import com.iliyabrook.dragoman.ui.components.LanguagePairCard
import com.iliyabrook.dragoman.ui.components.LanguagePickerSheet
import com.iliyabrook.dragoman.ui.components.PaperBackground
import com.iliyabrook.dragoman.ui.components.PickerMode
import com.iliyabrook.dragoman.ui.components.Wordmark
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.Mint
import com.iliyabrook.dragoman.ui.theme.ThemeMode
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import com.iliyabrook.dragoman.ui.viewmodel.SettingsViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onPrivacy: () -> Unit,
    onLicenses: () -> Unit,
    onReplayWelcome: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picker by remember { mutableStateOf<PickerMode?>(null) }
    var confirmDeleteModels by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var swapError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refreshStorage() }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) viewModel.updateShowOverlay(true)
    }

    val dirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            viewModel.updateDiagOutputDir(uri.toString())
        }
    }

    PaperBackground(modifier = Modifier.fillMaxSize()) {
        val current = settings
        if (current == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Coral)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Wordmark()
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = stringResource(R.string.settings_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = Coral,
                    modifier = Modifier.padding(top = 2.dp, bottom = 18.dp),
                )

                SettingsSection(title = stringResource(R.string.settings_section_languages)) {
                    LanguagePairCard(
                        sourceCode = current.sourceLanguage,
                        targetCode = current.targetLanguage,
                        onSourceClick = { picker = PickerMode.SOURCE },
                        onTargetClick = { picker = PickerMode.TARGET },
                        onSwap = {
                            if (LanguageCatalog.isSpeechReady(current.targetLanguage)) {
                                viewModel.swapLanguages()
                            } else {
                                swapError = true
                            }
                        },
                        enabled = true,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_language_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.settings_section_voice)) {
                    SwitchRow(
                        title = stringResource(R.string.settings_auto_speak),
                        subtitle = stringResource(R.string.settings_auto_speak_desc),
                        checked = current.autoSpeak,
                        onCheckedChange = viewModel::updateAutoSpeak,
                    )
                    SettingsDivider()
                    SliderRow(
                        title = stringResource(R.string.settings_speed),
                        value = current.ttsSpeed,
                        range = 0.5f..2.0f,
                        steps = 5,
                        valueLabel = "%.1fx".format(Locale.US, current.ttsSpeed),
                        onValueChange = viewModel::updateTtsSpeed,
                    )
                    SliderRow(
                        title = stringResource(R.string.settings_volume),
                        value = current.ttsVolume,
                        range = 0.1f..1.0f,
                        steps = 4,
                        valueLabel = "${(current.ttsVolume * 100).toInt()}%",
                        onValueChange = viewModel::updateTtsVolume,
                    )
                    SettingsDivider()
                    SwitchRow(
                        title = stringResource(R.string.settings_duck),
                        subtitle = stringResource(R.string.settings_duck_desc),
                        checked = current.duckAudio,
                        onCheckedChange = viewModel::updateDuckAudio,
                    )
                    SwitchRow(
                        title = stringResource(R.string.settings_mute_mic),
                        subtitle = stringResource(R.string.settings_mute_mic_desc),
                        checked = current.muteMicDuringTts,
                        onCheckedChange = viewModel::updateMuteMicDuringTts,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.settings_section_subtitles)) {
                    SwitchRow(
                        title = stringResource(R.string.settings_show_original),
                        subtitle = stringResource(R.string.settings_show_original_desc),
                        checked = current.showOriginalText,
                        onCheckedChange = viewModel::updateShowOriginalText,
                    )
                    SwitchRow(
                        title = stringResource(R.string.settings_show_partial),
                        subtitle = stringResource(R.string.settings_show_partial_desc),
                        checked = current.showPartialText,
                        onCheckedChange = viewModel::updateShowPartialText,
                    )
                    SettingsDivider()
                    SliderRow(
                        title = stringResource(R.string.settings_text_size),
                        value = current.textScale,
                        range = 0.85f..1.30f,
                        steps = 8,
                        valueLabel = "${(current.textScale * 100).toInt()}%",
                        onValueChange = viewModel::updateTextScale,
                    )
                    SettingsDivider()
                    SwitchRow(
                        title = stringResource(R.string.settings_overlay),
                        subtitle = stringResource(R.string.settings_overlay_desc),
                        checked = current.showOverlay,
                        onCheckedChange = { enabled ->
                            if (enabled && !Settings.canDrawOverlays(context)) {
                                overlayLauncher.launch(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            } else {
                                viewModel.updateShowOverlay(enabled)
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.type_auto)) {
                    SwitchRow(
                        title = stringResource(R.string.settings_autodetect),
                        subtitle = stringResource(R.string.settings_autodetect_desc),
                        checked = current.autoDetectTyped,
                        onCheckedChange = viewModel::updateAutoDetectTyped,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.settings_section_privacy)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = Mint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_privacy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onPrivacy, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_policy),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SettingsDivider()
                    InfoRow(
                        title = stringResource(R.string.settings_storage),
                        subtitle = stringResource(
                            R.string.settings_storage_desc,
                            formatBytes(storageBytes)
                        ),
                    )
                    if (storageBytes > 0) {
                        TextButton(
                            onClick = { confirmDeleteModels = true },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_delete_models),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.settings_models_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SettingsDivider()
                    ActionRow(
                        title = stringResource(R.string.action_clear_history),
                        subtitle = stringResource(R.string.settings_clear_history_desc),
                        onClick = { confirmClear = true },
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.settings_section_app)) {
                    AppLanguageRow()
                    SettingsDivider()
                    ActionRow(
                        title = stringResource(R.string.settings_tts_settings),
                        subtitle = stringResource(R.string.settings_tts_settings_desc),
                        icon = Icons.Default.VolumeUp,
                        onClick = { ShareUtils.openTtsSettings(context) },
                    )
                    SettingsDivider()
                    ActionRow(
                        title = stringResource(R.string.action_rate),
                        icon = Icons.Default.Star,
                        onClick = {
                            ShareUtils.openAppStore(context, context.packageName)
                        },
                    )
                    ActionRow(
                        title = stringResource(R.string.action_share_app),
                        icon = Icons.Default.Share,
                        onClick = { ShareUtils.shareApp(context, context.packageName) },
                    )
                    SettingsDivider()
                    ActionRow(
                        title = stringResource(R.string.action_replay_welcome),
                        subtitle = stringResource(R.string.settings_replay_welcome_desc),
                        onClick = onReplayWelcome,
                    )
                    SettingsDivider()
                    ActionRow(
                        title = stringResource(R.string.licenses_title),
                        icon = Icons.Default.OpenInNew,
                        onClick = onLicenses,
                    )
                    SettingsDivider()
                    Text(
                        text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_made),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                SettingsSection(title = stringResource(R.string.settings_section_troubleshooting)) {
                    SwitchRow(
                        title = stringResource(R.string.settings_diagnostics),
                        subtitle = stringResource(R.string.settings_diagnostics_desc),
                        checked = current.audioDiagnostics,
                        onCheckedChange = viewModel::updateAudioDiagnostics,
                    )
                    if (current.audioDiagnostics) {
                        SettingsDivider()
                        ActionRow(
                            title = stringResource(R.string.settings_output_dir),
                            subtitle = if (current.diagOutputDir.isBlank()) {
                                stringResource(R.string.settings_output_default)
                            } else {
                                current.diagOutputDir.toUri().lastPathSegment
                                    ?: stringResource(R.string.settings_output_custom)
                            },
                            onClick = { dirLauncher.launch(null) },
                        )
                        if (current.diagOutputDir.isNotBlank()) {
                            TextButton(onClick = { viewModel.updateDiagOutputDir("") }) {
                                Text(stringResource(R.string.action_reset))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    when (picker) {
        PickerMode.SOURCE -> LanguagePickerSheet(
            mode = PickerMode.SOURCE,
            selectedCode = settings?.sourceLanguage ?: "en",
            onSelect = viewModel::updateSourceLanguage,
            onDismiss = { picker = null },
        )
        PickerMode.TARGET -> LanguagePickerSheet(
            mode = PickerMode.TARGET,
            selectedCode = settings?.targetLanguage ?: "es",
            onSelect = viewModel::updateTargetLanguage,
            onDismiss = { picker = null },
        )
        null -> Unit
    }

    if (confirmDeleteModels) {
        AlertDialog(
            onDismissRequest = { confirmDeleteModels = false },
            title = { Text(stringResource(R.string.action_delete_models)) },
            text = { Text(stringResource(R.string.settings_delete_models_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteModels = false
                        viewModel.deleteSpeechModels()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteModels = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (swapError) {
        AlertDialog(
            onDismissRequest = { swapError = false },
            title = { Text(stringResource(R.string.action_swap)) },
            text = { Text(stringResource(R.string.language_swap_unavailable)) },
            confirmButton = {
                TextButton(onClick = { swapError = false }) {
                    Text(stringResource(R.string.ok))
                }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.action_clear_history)) },
            text = { Text(stringResource(R.string.transcript_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        viewModel.clearHistory()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.clear),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun InfoRow(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(vertical = 5.dp),
    )
}

@Composable
private fun AppLanguageRow() {
    val context = LocalContext.current
    val languages = remember {
        listOf(
            "" to null,
            "en" to "English",
            "ru" to "Русский",
            "uk" to "Українська",
            "es" to "Español",
            "de" to "Deutsch",
            "fr" to "Français",
        )
    }
    val systemLabel = stringResource(R.string.app_language_system)
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    val currentTag = if (currentLocales.isEmpty) "" else currentLocales.toLanguageTags()
    val selected = languages.firstOrNull { (tag, _) ->
        if (tag.isEmpty()) currentLocales.isEmpty
        else currentTag.startsWith(tag, ignoreCase = true)
    } ?: ("" to null)
    val selectedLabel = if (selected.first.isEmpty()) systemLabel else selected.second ?: systemLabel
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_app_language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            languages.forEach { (tag, name) ->
                DropdownMenuItem(
                    text = {
                        Text(if (tag.isEmpty()) systemLabel else name ?: tag)
                    },
                    onClick = {
                        expanded = false
                        val locales = if (tag.isEmpty()) {
                            LocaleListCompat.getEmptyLocaleList()
                        } else {
                            LocaleListCompat.forLanguageTags(tag)
                        }
                        AppCompatDelegate.setApplicationLocales(locales)
                    },
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(Locale.getDefault(), "%.1f GB", mb / 1024)
    else String.format(Locale.getDefault(), "%.0f MB", mb)
}
