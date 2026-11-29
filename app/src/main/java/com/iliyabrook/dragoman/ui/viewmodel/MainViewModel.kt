package com.iliyabrook.dragoman.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.asr.SpeechRecognizer
import com.iliyabrook.dragoman.audio.AudioCaptureManager
import com.iliyabrook.dragoman.data.AppSettings
import com.iliyabrook.dragoman.data.ModelDownloader
import com.iliyabrook.dragoman.data.ModelStatus
import com.iliyabrook.dragoman.data.SettingsRepository
import com.iliyabrook.dragoman.data.TranslationState
import com.iliyabrook.dragoman.data.TranslationUiState
import com.iliyabrook.dragoman.service.TranslationService
import com.iliyabrook.dragoman.translation.LanguageDetector
import com.iliyabrook.dragoman.translation.MlKitTranslator
import com.iliyabrook.dragoman.translation.TranslationError
import com.iliyabrook.dragoman.translation.TranslationException
import com.iliyabrook.dragoman.tts.TtsEngine
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TypedTranslationState(
    val isTranslating: Boolean = false,
    val sourceLanguage: String? = null,
    val translated: String? = null,
    val error: String? = null,
    val lastInput: String = "",
)

@HiltViewModel
class MainViewModel @Inject constructor(
    application: Application,
    private val translationUiState: TranslationUiState,
    private val settingsRepository: SettingsRepository,
    private val modelDownloader: ModelDownloader,
    private val audioCaptureManager: AudioCaptureManager,
    private val speechRecognizer: SpeechRecognizer,
    private val translator: MlKitTranslator,
    private val languageDetector: LanguageDetector,
    private val ttsEngine: TtsEngine,
) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MainViewModel"
        private const val STARTING_TIMEOUT_MS = 30_000L
    }

    val state: StateFlow<TranslationState> = translationUiState.state
    val audioLevel: StateFlow<Float> = audioCaptureManager.audioLevel
    val prepStatus: StateFlow<ModelStatus> = modelDownloader.status
    val ttsLanguageAvailable: StateFlow<Boolean> = ttsEngine.isLanguageAvailable

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _isPrepared = MutableStateFlow(false)
    val isPrepared: StateFlow<Boolean> = _isPrepared.asStateFlow()

    private val _typedState = MutableStateFlow(TypedTranslationState())
    val typedState: StateFlow<TypedTranslationState> = _typedState.asStateFlow()

    val estimatedModelBytes: Long
        get() = modelDownloader.estimatedModelSize(settings.value.sourceLanguage)

    private var prepareJob: Job? = null
    private var typedJob: Job? = null
    private var startingTimeoutJob: Job? = null
    private var pendingStart = false
    private val prepMutex = Mutex()

    init {
        observePair()
        if (settings.value.onboardingComplete) {
            refreshPipeline()
        }
    }

    private fun observePair() {
        viewModelScope.launch {
            settingsRepository.settings
                .distinctUntilChangedBy { it.sourceLanguage to it.targetLanguage }
                .collect { settings ->
                    if (!settings.onboardingComplete) return@collect
                    ttsEngine.setLanguage(settings.targetLanguage)
                    refreshPipeline()
                }
        }
    }

    /**
     * Loads what is already on disk. Never starts a large download silently:
     * if the speech model is missing, the UI shows a Prepare card.
     */
    private fun refreshPipeline() {
        prepareJob?.cancel()
        prepareJob = viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val src = settings.sourceLanguage
            val tgt = settings.targetLanguage
            _isPrepared.value = false

            if (!modelDownloader.isModelReady(src)) {
                modelDownloader.updateStatus(ModelStatus.NotDownloaded)
                return@launch
            }

            modelDownloader.updateStatus(
                ModelStatus.Initializing(getApplication<Application>().getString(R.string.preparing_voice))
            )
            val ok = initializePipeline(src, tgt, downloadModel = false)
            if (ok) {
                modelDownloader.updateStatus(ModelStatus.Ready)
                _isPrepared.value = true
            }
        }
    }

    /** Explicit user action: download the source model if necessary, then load it. */
    fun preparePipeline() {
        if (prepareJob?.isActive == true) return
        prepareJob = viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val src = settings.sourceLanguage
            val tgt = settings.targetLanguage
            _isPrepared.value = false

            if (!modelDownloader.isModelReady(src)) {
                modelDownloader.ensureModelAvailable(src)
                if (!modelDownloader.isModelReady(src)) {
                    if (modelDownloader.status.value !is ModelStatus.Error) {
                        modelDownloader.updateStatus(
                            ModelStatus.Error(
                                getApplication<Application>()
                                    .getString(R.string.error_speech_model_download)
                            )
                        )
                    }
                    return@launch
                }
            }

            val ok = initializePipeline(src, tgt, downloadModel = true)
            if (ok) {
                modelDownloader.updateStatus(ModelStatus.Ready)
                _isPrepared.value = true
                if (pendingStart) {
                    pendingStart = false
                    startTranslation()
                }
            } else {
                pendingStart = false
            }
        }
    }

    private suspend fun initializePipeline(
        src: String,
        tgt: String,
        downloadModel: Boolean,
    ): Boolean = prepMutex.withLock {
        initializePipelineLocked(src, tgt, downloadModel)
    }

    private suspend fun initializePipelineLocked(
        src: String,
        tgt: String,
        downloadModel: Boolean,
    ): Boolean {
        val app = getApplication<Application>()
        return try {
            if (downloadModel && src == "en" && !modelDownloader.isPunctModelReady()) {
                // Punctuation is a nice-to-have; never block the pipeline on it.
                viewModelScope.launch {
                    runCatching { modelDownloader.ensurePunctModelAvailable() }
                }
            }

            if (!modelDownloader.isModelReady(src)) {
                if (!downloadModel) return false
                modelDownloader.ensureModelAvailable(src)
                if (!modelDownloader.isModelReady(src)) return false
            }

            modelDownloader.updateStatus(
                ModelStatus.Initializing(app.getString(R.string.preparing_speech))
            )
            if (!speechRecognizer.isReady.value ||
                speechRecognizer.currentLanguage.value != src
            ) {
                if (speechRecognizer.isReady.value) speechRecognizer.release()
                speechRecognizer.initialize(
                    modelDownloader.getModelDir(src).absolutePath,
                    src
                )
                if (src == "en" && modelDownloader.isPunctModelReady()) {
                    speechRecognizer.initializePunctuation(
                        modelDownloader.getPunctModelDir().absolutePath
                    )
                }
            }
            ttsEngine.initialize(LanguageCatalog.ttsLocale(tgt))
            ttsEngine.setLanguage(tgt)

            modelDownloader.updateStatus(
                ModelStatus.Initializing(app.getString(R.string.preparing_translation))
            )
            val prepared = translator.prepare(src, tgt)
            if (prepared.isFailure) {
                val error = prepared.exceptionOrNull()
                modelDownloader.updateStatus(
                    ModelStatus.Error(translationErrorMessage(error, app))
                )
                return false
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "Pipeline preparation failed", e)
            modelDownloader.updateStatus(
                ModelStatus.Error(e.message ?: app.getString(R.string.error_prepare))
            )
            false
        }
    }

    fun startTranslation() {
        if (!_isPrepared.value) {
            pendingStart = true
            preparePipeline()
            return
        }
        translationUiState.setStarting(true)
        launchStartingTimeout()
        val intent = Intent(getApplication(), TranslationService::class.java).apply {
            action = TranslationService.ACTION_START
            putExtra(TranslationService.EXTRA_AUDIO_SOURCE, settings.value.audioSource.name)
        }
        getApplication<Application>().startForegroundService(intent)
    }

    fun startTranslationWithProjection(resultCode: Int, data: Intent) {
        if (!_isPrepared.value) {
            preparePipeline()
            return
        }
        translationUiState.setStarting(true)
        launchStartingTimeout()
        val intent = Intent(getApplication(), TranslationService::class.java).apply {
            action = TranslationService.ACTION_START
            putExtra(
                TranslationService.EXTRA_AUDIO_SOURCE,
                AudioCaptureManager.Source.SYSTEM_AUDIO.name
            )
            putExtra(TranslationService.EXTRA_PROJECTION_RESULT_CODE, resultCode)
            putExtra(TranslationService.EXTRA_PROJECTION_DATA, data)
        }
        getApplication<Application>().startForegroundService(intent)
    }

    fun stopTranslation() {
        val intent = Intent(getApplication(), TranslationService::class.java).apply {
            action = TranslationService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }

    fun pauseTranslation() {
        val intent = Intent(getApplication(), TranslationService::class.java).apply {
            action = TranslationService.ACTION_PAUSE
        }
        getApplication<Application>().startService(intent)
    }

    fun resumeTranslation() {
        val intent = Intent(getApplication(), TranslationService::class.java).apply {
            action = TranslationService.ACTION_RESUME
        }
        getApplication<Application>().startService(intent)
    }

    private fun launchStartingTimeout() {
        startingTimeoutJob?.cancel()
        startingTimeoutJob = viewModelScope.launch {
            delay(STARTING_TIMEOUT_MS)
            if (translationUiState.state.value.isStarting) {
                translationUiState.setStarting(false)
                translationUiState.setError(
                    getApplication<Application>().getString(R.string.error_start_timeout)
                )
            }
        }
    }

    fun updateAudioSource(source: AudioCaptureManager.Source) {
        viewModelScope.launch { settingsRepository.updateAudioSource(source) }
    }

    fun updateSourceLanguage(code: String) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val target = if (code == current.targetLanguage) {
                LanguageCatalog.alternateTarget(code, current.targetLanguage)
            } else {
                current.targetLanguage
            }
            settingsRepository.updateLanguagePair(code, target)
        }
    }

    fun updateTargetLanguage(code: String) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val source = if (code == current.sourceLanguage) {
                LanguageCatalog.speechLanguages.firstOrNull { it.code != code }?.code ?: "en"
            } else {
                current.sourceLanguage
            }
            settingsRepository.updateLanguagePair(source, code)
        }
    }

    fun swapLanguages() {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            if (LanguageCatalog.isSpeechReady(current.targetLanguage)) {
                settingsRepository.updateLanguagePair(
                    current.targetLanguage,
                    current.sourceLanguage
                )
            } else {
                translationUiState.setError(
                    getApplication<Application>().getString(R.string.language_swap_unavailable)
                )
            }
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoSpeak(enabled) }
    }

    fun setAutoDetectTyped(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoDetectTyped(enabled) }
    }

    fun setOverlayEnabled(enabled: Boolean, isRunning: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateShowOverlay(enabled)
            if (isRunning) {
                val intent = Intent(getApplication(), TranslationService::class.java).apply {
                    action = if (enabled) TranslationService.ACTION_SHOW_OVERLAY
                    else TranslationService.ACTION_HIDE_OVERLAY
                }
                getApplication<Application>().startService(intent)
            }
        }
    }

    fun clearError() {
        translationUiState.clearError()
    }

    fun clearHistory() {
        translationUiState.clearHistory()
    }

    fun speak(text: String) {
        ttsEngine.speak(text)
    }

    fun translateTyped(text: String) {
        if (text.isBlank()) return
        typedJob?.cancel()
        typedJob = viewModelScope.launch {
            _typedState.value = TypedTranslationState(
                isTranslating = true,
                lastInput = text,
            )
            val settings = settingsRepository.settings.first()
            val detected = if (settings.autoDetectTyped) languageDetector.detect(text) else null
            var source = detected?.code ?: settings.sourceLanguage
            var target = settings.targetLanguage
            if (source == target) {
                target = LanguageCatalog.alternateTarget(source, target)
            }
            _typedState.value = _typedState.value.copy(sourceLanguage = source)

            translator.translate(text, source, target)
                .onSuccess { translated ->
                    translationUiState.addTypedSegment(text, source, target)
                    if (settings.autoSpeak) ttsEngine.speak(translated)
                    _typedState.value = TypedTranslationState(
                        isTranslating = false,
                        sourceLanguage = source,
                        translated = translated,
                        lastInput = text,
                    )
                }
                .onFailure { error ->
                    _typedState.value = TypedTranslationState(
                        isTranslating = false,
                        sourceLanguage = source,
                        error = translationErrorMessage(error, getApplication()),
                        lastInput = text,
                    )
                }
        }
    }

    fun clearTyped() {
        typedJob?.cancel()
        _typedState.value = TypedTranslationState()
    }

    fun deleteSpeechModels() {
        prepareJob?.cancel()
        runCatching { speechRecognizer.release() }
        modelDownloader.deleteAllModels()
        _isPrepared.value = false
        modelDownloader.updateStatus(ModelStatus.NotDownloaded)
    }

    fun retry() {
        preparePipeline()
    }

    private fun translationErrorMessage(error: Throwable?, app: Application): String {
        val reason = (error as? TranslationException)?.reason
        return when (reason) {
            TranslationError.UNSUPPORTED_LANGUAGE -> app.getString(R.string.error_translation_unsupported)
            TranslationError.PLAY_SERVICES_UNAVAILABLE -> app.getString(R.string.error_play_services)
            TranslationError.MODEL_DOWNLOAD_FAILED,
            TranslationError.MODEL_MISSING,
            TranslationError.NETWORK -> app.getString(R.string.error_translation_model)
            else -> app.getString(R.string.error_translation_unknown)
        }
    }
}
