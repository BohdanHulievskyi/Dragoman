package com.iliyabrook.dragoman.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.iliyabrook.dragoman.DragomanApp
import com.iliyabrook.dragoman.MainActivity
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.asr.SpeechRecognizer
import com.iliyabrook.dragoman.audio.AudioCaptureManager
import com.iliyabrook.dragoman.audio.AudioDiagnostics
import com.iliyabrook.dragoman.data.ModelDownloader
import com.iliyabrook.dragoman.data.SettingsRepository
import com.iliyabrook.dragoman.data.TranslationUiState
import com.iliyabrook.dragoman.overlay.SubtitleOverlayController
import com.iliyabrook.dragoman.translation.TextTranslator
import com.iliyabrook.dragoman.translation.TranslationError
import com.iliyabrook.dragoman.translation.TranslationException
import com.iliyabrook.dragoman.tts.TtsEngine
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

@AndroidEntryPoint
class TranslationService : Service() {

    companion object {
        private const val TAG = "TranslationService"
        const val ACTION_START = "com.iliyabrook.dragoman.START"
        const val ACTION_STOP = "com.iliyabrook.dragoman.STOP"
        const val ACTION_PAUSE = "com.iliyabrook.dragoman.PAUSE"
        const val ACTION_RESUME = "com.iliyabrook.dragoman.RESUME"
        const val ACTION_SHOW_OVERLAY = "com.iliyabrook.dragoman.SHOW_OVERLAY"
        const val ACTION_HIDE_OVERLAY = "com.iliyabrook.dragoman.HIDE_OVERLAY"
        const val EXTRA_AUDIO_SOURCE = "audio_source"
        const val EXTRA_PROJECTION_RESULT_CODE = "projection_result_code"
        const val EXTRA_PROJECTION_DATA = "projection_data"
        private const val NOTIFICATION_ID = 1
        private const val MAX_CONCURRENT_TRANSLATIONS = 3
    }

    @Inject lateinit var audioCaptureManager: AudioCaptureManager
    @Inject lateinit var speechRecognizer: SpeechRecognizer
    @Inject lateinit var translator: TextTranslator
    @Inject lateinit var ttsEngine: TtsEngine
    @Inject lateinit var uiState: TranslationUiState
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var modelDownloader: ModelDownloader
    @Inject lateinit var overlayController: SubtitleOverlayController

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var pipelineJob: Job? = null
    private var overlayJob: Job? = null
    private var settingsJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile private var isPaused = false
    @Volatile private var autoSpeak = true
    @Volatile private var currentAudioSource = AudioCaptureManager.Source.MICROPHONE
    private var mediaProjection: MediaProjection? = null
    private val isStopping = AtomicBoolean(false)

    private val segmentCounter = AtomicLong(0)
    private val translationBuffer = ConcurrentHashMap<Long, String>()
    private val nextTtsSeqNum = AtomicLong(0)
    private val ttsFlushLock = Any()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sourceName = intent.getStringExtra(EXTRA_AUDIO_SOURCE)
                currentAudioSource = try {
                    AudioCaptureManager.Source.valueOf(sourceName ?: "MICROPHONE")
                } catch (_: Exception) {
                    AudioCaptureManager.Source.MICROPHONE
                }
                startPipeline(intent)
            }
            ACTION_STOP -> stopPipeline()
            ACTION_PAUSE -> pausePipeline()
            ACTION_RESUME -> resumePipeline()
            ACTION_SHOW_OVERLAY -> {
                if (pipelineJob?.isActive == true) {
                    val shown = overlayController.show(this) {
                        serviceScope.launch {
                            settingsRepository.updateShowOverlay(false)
                            overlayController.hide()
                        }
                    }
                    if (shown) startOverlayUpdates()
                }
            }
            ACTION_HIDE_OVERLAY -> {
                overlayController.hide()
                serviceScope.launch { settingsRepository.updateShowOverlay(false) }
            }
            null -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startPipeline(intent: Intent) {
        if (pipelineJob?.isActive == true) {
            Log.d(TAG, "Pipeline already active")
            return
        }
        isStopping.set(false)
        startForegroundNotification()

        if (currentAudioSource == AudioCaptureManager.Source.SYSTEM_AUDIO) {
            val resultCode = intent.getIntExtra(EXTRA_PROJECTION_RESULT_CODE, Int.MIN_VALUE)
            @Suppress("DEPRECATION")
            val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA, Intent::class.java)
            } else {
                intent.getParcelableExtra(EXTRA_PROJECTION_DATA)
            }
            if (resultCode != Activity.RESULT_OK || data == null) {
                uiState.setError(getString(R.string.error_projection_denied))
                stopPipeline()
                return
            }
            val projectionManager =
                getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = try {
                projectionManager.getMediaProjection(resultCode, data)
            } catch (e: Exception) {
                Log.e(TAG, "getMediaProjection failed", e)
                null
            }
            if (projection == null) {
                uiState.setError(getString(R.string.error_projection_failed))
                stopPipeline()
                return
            }
            mediaProjection = projection
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    Log.i(TAG, "MediaProjection stopped by system")
                    stopPipeline()
                }
            }, android.os.Handler(mainLooper))
            audioCaptureManager.setMediaProjection(projection)
        }

        segmentCounter.set(0)
        translationBuffer.clear()
        nextTtsSeqNum.set(0)
        uiState.clearSession()
        uiState.setStarting(true)

        settingsJob?.cancel()
        settingsJob = serviceScope.launch {
            settingsRepository.settings.collect { settings ->
                autoSpeak = settings.autoSpeak
                ttsEngine.setSpeechRate(settings.ttsSpeed)
                ttsEngine.setPitch(settings.ttsPitch)
                ttsEngine.setVolume(settings.ttsVolume)
                ttsEngine.setDuckingEnabled(settings.duckAudio)
            }
        }

        acquireWakeLock()
        pipelineJob = serviceScope.launch {
            try {
                val settings = settingsRepository.settings.first()
                val srcLang = settings.sourceLanguage
                val tgtLang = settings.targetLanguage

                if (!modelDownloader.isModelReady(srcLang)) {
                    uiState.setError(getString(R.string.error_speech_model_missing))
                    stopPipeline()
                    return@launch
                }

                val needsInit = !speechRecognizer.isReady.value ||
                    speechRecognizer.currentLanguage.value != srcLang
                if (needsInit) {
                    if (speechRecognizer.isReady.value) speechRecognizer.release()
                    speechRecognizer.initialize(
                        modelDownloader.getModelDir(srcLang).absolutePath,
                        srcLang
                    )
                    if (srcLang == "en" && modelDownloader.isPunctModelReady()) {
                        speechRecognizer.initializePunctuation(
                            modelDownloader.getPunctModelDir().absolutePath
                        )
                    }
                }

                val prepared = translator.prepare(srcLang, tgtLang)
                if (prepared.isFailure) {
                    uiState.setError(
                        translationErrorMessage(prepared.exceptionOrNull() ?: Exception())
                    )
                    stopPipeline()
                    return@launch
                }

                ttsEngine.initialize(LanguageCatalog.ttsLocale(tgtLang))
                ttsEngine.setSpeechRate(settings.ttsSpeed)
                ttsEngine.setPitch(settings.ttsPitch)
                ttsEngine.setVolume(settings.ttsVolume)
                ttsEngine.setDuckingEnabled(settings.duckAudio)

                uiState.setRunning(true)
                uiState.setError(null)

                if (settings.showOverlay) {
                    val shown = overlayController.show(this@TranslationService) {
                        serviceScope.launch {
                            settingsRepository.updateShowOverlay(false)
                            overlayController.hide()
                        }
                    }
                    if (!shown) {
                        serviceScope.launch { settingsRepository.updateShowOverlay(false) }
                    } else {
                        startOverlayUpdates()
                    }
                }

                val rawAudioFlow = audioCaptureManager.startCapture(currentAudioSource)
                val audioFlow = if (settings.muteMicDuringTts) {
                    rawAudioFlow.filter { !ttsEngine.isSpeaking.value }
                } else {
                    rawAudioFlow
                }

                audioCaptureManager.diagnostics = if (settings.audioDiagnostics) {
                    AudioDiagnostics(this@TranslationService, settings.diagOutputDir)
                } else {
                    null
                }

                speechRecognizer.startRecognition(audioFlow)

                launch {
                    speechRecognizer.partialText.collect { text ->
                        if (!isPaused) uiState.updatePartial(text)
                    }
                }

                launch {
                    val translationSemaphore = Semaphore(MAX_CONCURRENT_TRANSLATIONS)
                    var errorShown = false
                    speechRecognizer.recognizedSegments.collect { segment ->
                        if (isPaused) return@collect

                        val seqNum = segmentCounter.getAndIncrement()
                        uiState.addSegment(seqNum, segment, srcLang, tgtLang)

                        launch {
                            translationSemaphore.acquire()
                            try {
                                translator.translate(segment, srcLang, tgtLang)
                                    .onSuccess { translated ->
                                        uiState.setTranslation(seqNum, translated)
                                        if (autoSpeak) {
                                            translationBuffer[seqNum] = translated
                                            flushTtsBuffer()
                                        }
                                    }
                                    .onFailure { error ->
                                        Log.e(TAG, "Translation failed for #$seqNum", error)
                                        uiState.markFailed(seqNum)
                                        if (autoSpeak) {
                                            // Keep the spoken queue moving past a failed line.
                                            translationBuffer[seqNum] = ""
                                            flushTtsBuffer()
                                        }
                                        if (!errorShown) {
                                            errorShown = true
                                            uiState.setError(translationErrorMessage(error))
                                        }
                                    }
                            } finally {
                                translationSemaphore.release()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Pipeline error", e)
                uiState.setError(getString(R.string.error_pipeline, e.message ?: ""))
                stopPipeline()
            }
        }
    }

    private fun startOverlayUpdates() {
        overlayJob?.cancel()
        overlayJob = serviceScope.launch {
            uiState.state.collect { overlayController.update(it) }
        }
    }

    private fun flushTtsBuffer() {
        synchronized(ttsFlushLock) {
            while (true) {
                val next = nextTtsSeqNum.get()
                val text = translationBuffer.remove(next) ?: break
                if (text.isNotBlank() && !isPaused) {
                    ttsEngine.speak(text)
                }
                nextTtsSeqNum.incrementAndGet()
            }
        }
    }

    private fun translationErrorMessage(error: Throwable): String {
        val reason = (error as? TranslationException)?.reason
        return when (reason) {
            TranslationError.UNSUPPORTED_LANGUAGE -> getString(R.string.error_translation_unsupported)
            TranslationError.PLAY_SERVICES_UNAVAILABLE -> getString(R.string.error_play_services)
            TranslationError.MODEL_DOWNLOAD_FAILED,
            TranslationError.MODEL_MISSING,
            TranslationError.NETWORK -> getString(R.string.error_translation_model)
            else -> getString(R.string.error_translation_unknown)
        }
    }

    private fun pausePipeline() {
        if (pipelineJob?.isActive != true) return
        isPaused = true
        ttsEngine.stop()
        uiState.setPaused(true)
        uiState.updatePartial("")
        updateNotification(paused = true)
    }

    private fun resumePipeline() {
        if (pipelineJob?.isActive != true) return
        isPaused = false
        uiState.setPaused(false)
        updateNotification(paused = false)
    }

    private fun stopPipeline() {
        if (!isStopping.compareAndSet(false, true)) return
        pipelineJob?.cancel()
        pipelineJob = null
        overlayJob?.cancel()
        overlayJob = null
        settingsJob?.cancel()
        settingsJob = null
        speechRecognizer.stopRecognition()
        audioCaptureManager.stopCapture()
        audioCaptureManager.releaseMediaProjection()
        mediaProjection = null
        audioCaptureManager.diagnostics = null
        ttsEngine.stop()
        overlayController.hide()
        translationBuffer.clear()
        uiState.setRunning(false)
        uiState.setStarting(false)
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Dragoman::Listening"
        ).apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun startForegroundNotification() {
        val notification = buildNotification(paused = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val serviceType = when (currentAudioSource) {
                AudioCaptureManager.Source.MICROPHONE ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                AudioCaptureManager.Source.SYSTEM_AUDIO ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            startForeground(NOTIFICATION_ID, notification, serviceType)
        } else {
            if (currentAudioSource == AudioCaptureManager.Source.SYSTEM_AUDIO) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun updateNotification(paused: Boolean) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(paused))
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TranslationService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val pauseResumeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, TranslationService::class.java).apply {
                action = if (paused) ACTION_RESUME else ACTION_PAUSE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val sourceLabel = when (currentAudioSource) {
            AudioCaptureManager.Source.MICROPHONE -> getString(R.string.audio_source_microphone)
            AudioCaptureManager.Source.SYSTEM_AUDIO -> getString(R.string.audio_source_system_audio)
        }
        val title = if (paused) {
            getString(R.string.notification_title_paused)
        } else {
            getString(R.string.notification_title_active)
        }
        val text = if (paused) {
            getString(R.string.notification_text_paused)
        } else {
            getString(R.string.notification_text_active, sourceLabel)
        }

        return NotificationCompat.Builder(this, DragomanApp.CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setUsesChronometer(!paused)
            .addAction(
                0,
                if (paused) getString(R.string.notification_action_resume)
                else getString(R.string.notification_action_pause),
                pauseResumeIntent
            )
            .addAction(
                R.drawable.ic_stop_notification,
                getString(R.string.notification_action_stop),
                stopIntent
            )
            .build()
    }

    override fun onDestroy() {
        pipelineJob?.cancel()
        overlayJob?.cancel()
        settingsJob?.cancel()
        serviceScope.cancel()
        releaseWakeLock()
        runCatching { speechRecognizer.stopRecognition() }
        runCatching { audioCaptureManager.stopCapture() }
        runCatching { audioCaptureManager.releaseMediaProjection() }
        runCatching { overlayController.hide() }
        uiState.setRunning(false)
        uiState.setStarting(false)
        super.onDestroy()
    }
}
