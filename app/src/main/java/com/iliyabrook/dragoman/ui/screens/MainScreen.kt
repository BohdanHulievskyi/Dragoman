package com.iliyabrook.dragoman.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.audio.AudioCaptureManager
import com.iliyabrook.dragoman.data.ModelStatus
import com.iliyabrook.dragoman.data.TranscriptSegment
import com.iliyabrook.dragoman.share.ShareUtils
import com.iliyabrook.dragoman.ui.components.CompactLanguagePair
import com.iliyabrook.dragoman.ui.components.LanguagePairCard
import com.iliyabrook.dragoman.ui.components.LanguagePickerSheet
import com.iliyabrook.dragoman.ui.components.ListenOrb
import com.iliyabrook.dragoman.ui.components.ListeningStatus
import com.iliyabrook.dragoman.ui.components.PaperBackground
import com.iliyabrook.dragoman.ui.components.PickerMode
import com.iliyabrook.dragoman.ui.components.PostcardDialog
import com.iliyabrook.dragoman.ui.components.PrepareCard
import com.iliyabrook.dragoman.ui.components.TranscriptSheet
import com.iliyabrook.dragoman.ui.components.TranscriptStage
import com.iliyabrook.dragoman.ui.components.TypeTranslationSheet
import com.iliyabrook.dragoman.ui.components.Wordmark
import com.iliyabrook.dragoman.ui.theme.Coral
import com.iliyabrook.dragoman.ui.theme.Mint
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import com.iliyabrook.dragoman.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onNavigateToSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val prepStatus by viewModel.prepStatus.collectAsStateWithLifecycle()
    val isPrepared by viewModel.isPrepared.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val ttsAvailable by viewModel.ttsLanguageAvailable.collectAsStateWithLifecycle()
    val typedState by viewModel.typedState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var picker by remember { mutableStateOf<PickerMode?>(null) }
    var showType by remember { mutableStateOf(false) }
    var showTranscript by remember { mutableStateOf(false) }
    var postcardSegment by remember { mutableStateOf<TranscriptSegment?>(null) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    val micPermissionMessage = stringResource(R.string.error_no_mic_permission)
    val overlayDeniedMessage = stringResource(R.string.overlay_permission_denied)
    val copiedMessage = stringResource(R.string.transcript_copied)
    var pendingStart by remember { mutableStateOf<(() -> Unit)?>(null) }

    DisposableEffect(state.isRunning) {
        view.keepScreenOn = state.isRunning
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(state.error?.id) {
        val error = state.error ?: return@LaunchedEffect
        viewModel.clearError()
        snackbar.showSnackbar(error.message)
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            viewModel.startTranslationWithProjection(result.resultCode, result.data!!)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            pendingStart?.invoke()
        } else {
            scope.launch {
                snackbar.showSnackbar(micPermissionMessage)
            }
        }
        pendingStart = null
    }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            viewModel.setOverlayEnabled(true, state.isRunning)
        } else {
            scope.launch {
                snackbar.showSnackbar(overlayDeniedMessage)
            }
        }
    }

    fun startListening() {
        val action: () -> Unit = {
            if (settings.audioSource == AudioCaptureManager.Source.SYSTEM_AUDIO) {
                val manager = context.getSystemService(MediaProjectionManager::class.java)
                mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
            } else {
                viewModel.startTranslation()
            }
        }
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.RECORD_AUDIO
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isEmpty()) action() else {
            pendingStart = action
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    fun onOrbClick() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        when {
            state.isRunning -> viewModel.stopTranslation()
            state.isStarting -> Unit
            !isPrepared -> viewModel.preparePipeline()
            else -> startListening()
        }
    }

    PaperBackground(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp),
            ) {
                Header(
                    overlayEnabled = settings.showOverlay,
                    overlayActive = settings.showOverlay && state.isRunning,
                    onOverlayClick = {
                        if (settings.showOverlay) {
                            viewModel.setOverlayEnabled(false, state.isRunning)
                        } else if (Settings.canDrawOverlays(context)) {
                            viewModel.setOverlayEnabled(true, state.isRunning)
                        } else {
                            showOverlayDialog = true
                        }
                    },
                    onSettingsClick = onNavigateToSettings,
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (state.isRunning) {
                    CompactLanguagePair(
                        sourceCode = settings.sourceLanguage,
                        targetCode = settings.targetLanguage,
                        onClick = {},
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                } else {
                    LanguagePairCard(
                        sourceCode = settings.sourceLanguage,
                        targetCode = settings.targetLanguage,
                        onSourceClick = { picker = PickerMode.SOURCE },
                        onTargetClick = { picker = PickerMode.TARGET },
                        onSwap = { viewModel.swapLanguages() },
                        enabled = !state.isStarting,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (isPrepared || state.segments.isNotEmpty()) {
                        TranscriptStage(
                            state = state,
                            settings = settings,
                            onSpeak = viewModel::speak,
                            onCopy = { text ->
                                ShareUtils.copy(context, text)
                                scope.launch {
                                    snackbar.showSnackbar(copiedMessage)
                                }
                            },
                            onSharePostcard = { postcardSegment = it },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            PrepareCard(
                                status = prepStatus,
                                sourceLanguage = settings.sourceLanguage,
                                estimatedBytes = viewModel.estimatedModelBytes,
                                onPrepare = viewModel::preparePipeline,
                            )
                        }
                    }
                }

                if (state.isRunning) {
                    ListeningStatus(
                        state = state,
                        audioLevel = audioLevel,
                    )
                }

                AnimatedVisibility(
                    visible = settings.autoSpeak && isPrepared && !ttsAvailable,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    NoVoiceBanner(
                        targetLanguage = settings.targetLanguage,
                        onOpenSettings = {
                            ShareUtils.openTtsSettings(context)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Controls(
                    state = state,
                    settings = settings,
                    isPrepared = isPrepared,
                    audioLevel = audioLevel,
                    onSourceSelect = viewModel::updateAudioSource,
                    onVoiceToggle = { viewModel.setAutoSpeak(!settings.autoSpeak) },
                    onOrbClick = ::onOrbClick,
                    onTypeClick = {
                        viewModel.clearTyped()
                        showType = true
                    },
                    onTranscriptClick = { showTranscript = true },
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 128.dp, start = 20.dp, end = 20.dp),
            )
        }
    }

    when (picker) {
        PickerMode.SOURCE -> LanguagePickerSheet(
            mode = PickerMode.SOURCE,
            selectedCode = settings.sourceLanguage,
            onSelect = viewModel::updateSourceLanguage,
            onDismiss = { picker = null },
        )
        PickerMode.TARGET -> LanguagePickerSheet(
            mode = PickerMode.TARGET,
            selectedCode = settings.targetLanguage,
            onSelect = viewModel::updateTargetLanguage,
            onDismiss = { picker = null },
        )
        null -> Unit
    }

    if (showType) {
        TypeTranslationSheet(
            targetLanguage = settings.targetLanguage,
            autoDetect = settings.autoDetectTyped,
            state = typedState,
            onTranslate = viewModel::translateTyped,
            onToggleAutoDetect = { viewModel.setAutoDetectTyped(it) },
            onSpeak = viewModel::speak,
            onCopy = { text ->
                ShareUtils.copy(context, text)
                scope.launch {
                    snackbar.showSnackbar(copiedMessage)
                }
            },
            onDismiss = {
                showType = false
                viewModel.clearTyped()
            },
        )
    }

    if (showTranscript) {
        TranscriptSheet(
            segments = state.segments,
            onShare = { ShareUtils.shareTranscript(context, state.segments) },
            onClear = viewModel::clearHistory,
            onSpeak = viewModel::speak,
            onDismiss = { showTranscript = false },
        )
    }

    postcardSegment?.let { segment ->
        PostcardDialog(
            segment = segment,
            onShare = {
                ShareUtils.sharePostcard(context, segment)
                postcardSegment = null
            },
            onDismiss = { postcardSegment = null },
        )
    }

    if (showOverlayDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            title = { Text(stringResource(R.string.overlay_permission_title)) },
            text = { Text(stringResource(R.string.overlay_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayDialog = false
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        overlayLauncher.launch(intent)
                    }
                ) {
                    Text(stringResource(R.string.action_grant))
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun Header(
    overlayEnabled: Boolean,
    overlayActive: Boolean,
    onOverlayClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Wordmark()
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Box {
            IconButton(onClick = onOverlayClick) {
                Icon(
                    Icons.Default.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.action_overlay),
                    tint = if (overlayEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (overlayActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Mint)
                )
            }
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                Icons.Default.Settings,
                contentDescription = stringResource(R.string.action_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Controls(
    state: com.iliyabrook.dragoman.data.TranslationState,
    settings: com.iliyabrook.dragoman.data.AppSettings,
    isPrepared: Boolean,
    audioLevel: Float,
    onSourceSelect: (AudioCaptureManager.Source) -> Unit,
    onVoiceToggle: () -> Unit,
    onOrbClick: () -> Unit,
    onTypeClick: () -> Unit,
    onTranscriptClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SourceToggle(
                selected = settings.audioSource,
                enabled = !state.isRunning && !state.isStarting,
                onSelect = onSourceSelect,
            )
            VoiceToggle(
                enabled = settings.autoSpeak,
                onClick = onVoiceToggle,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SideControl(
                icon = Icons.Default.Keyboard,
                label = stringResource(R.string.action_type),
                enabled = !state.isStarting,
                onClick = onTypeClick,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ListenOrb(
                    isRunning = state.isRunning,
                    isStarting = state.isStarting,
                    audioLevel = audioLevel,
                    enabled = !state.isStarting,
                    contentDescription = stringResource(
                        when {
                            state.isRunning -> R.string.action_stop
                            isPrepared -> R.string.action_start_listening
                            else -> R.string.action_prepare
                        }
                    ),
                    onClick = onOrbClick,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        when {
                            state.isStarting -> R.string.main_preparing
                            state.isRunning -> R.string.main_stop_hint
                            !isPrepared -> R.string.action_prepare
                            else -> R.string.main_listen_hint
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SideControl(
                icon = Icons.Default.Subject,
                label = stringResource(R.string.action_transcript),
                enabled = state.segments.isNotEmpty(),
                onClick = onTranscriptClick,
            )
        }
    }
}

@Composable
private fun SourceToggle(
    selected: AudioCaptureManager.Source,
    enabled: Boolean,
    onSelect: (AudioCaptureManager.Source) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceOption(
            icon = Icons.Default.Mic,
            label = stringResource(R.string.main_mic),
            selected = selected == AudioCaptureManager.Source.MICROPHONE,
            enabled = enabled,
            onClick = { onSelect(AudioCaptureManager.Source.MICROPHONE) },
        )
        SourceOption(
            icon = Icons.Default.GraphicEq,
            label = stringResource(R.string.main_device),
            selected = selected == AudioCaptureManager.Source.SYSTEM_AUDIO,
            enabled = enabled,
            onClick = { onSelect(AudioCaptureManager.Source.SYSTEM_AUDIO) },
        )
    }
}

@Composable
private fun SourceOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VoiceToggle(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (enabled) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            if (enabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.main_voice),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SideControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.alpha(if (enabled) 1f else 0.35f),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NoVoiceBanner(
    targetLanguage: String,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.main_no_voice_title,
                    LanguageCatalog.nativeName(targetLanguage)
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.main_no_voice_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
            )
        }
        TextButton(onClick = onOpenSettings) {
            Text(
                text = stringResource(R.string.action_open_tts_settings),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}
