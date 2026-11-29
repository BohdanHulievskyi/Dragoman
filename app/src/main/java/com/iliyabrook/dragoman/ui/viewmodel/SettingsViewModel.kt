package com.iliyabrook.dragoman.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iliyabrook.dragoman.data.AppSettings
import com.iliyabrook.dragoman.data.ModelDownloader
import com.iliyabrook.dragoman.data.SettingsRepository
import com.iliyabrook.dragoman.data.TranslationUiState
import com.iliyabrook.dragoman.service.TranslationService
import com.iliyabrook.dragoman.ui.theme.ThemeMode
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val settingsRepository: SettingsRepository,
    private val modelDownloader: ModelDownloader,
    private val uiState: TranslationUiState,
) : AndroidViewModel(application) {

    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    init {
        refreshStorage()
    }

    fun refreshStorage() {
        viewModelScope.launch {
            _storageBytes.value = modelDownloader.totalSpeechModelSize()
        }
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
                val speech = LanguageCatalog.speechLanguages.firstOrNull { it.code != code }?.code ?: "en"
                speech
            } else {
                current.sourceLanguage
            }
            settingsRepository.updateLanguagePair(source, code)
        }
    }

    fun swapLanguages() {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val newSource = current.targetLanguage
            val newTarget = current.sourceLanguage
            if (LanguageCatalog.isSpeechReady(newSource)) {
                settingsRepository.updateLanguagePair(newSource, newTarget)
            } else {
                // The other side cannot be listened to yet; keep the pair intact.
                settingsRepository.updateLanguagePair(current.sourceLanguage, current.targetLanguage)
            }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
    }

    fun updateAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoSpeak(enabled) }
    }

    fun updateShowOriginalText(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowOriginalText(show) }
    }

    fun updateShowPartialText(show: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowPartialText(show) }
    }

    fun updateShowOverlay(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateShowOverlay(enabled)
            if (uiState.state.value.isRunning) {
                val intent = Intent(getApplication(), TranslationService::class.java).apply {
                    action = if (enabled) TranslationService.ACTION_SHOW_OVERLAY
                    else TranslationService.ACTION_HIDE_OVERLAY
                }
                getApplication<Application>().startService(intent)
            }
        }
    }

    fun updateAutoDetectTyped(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAutoDetectTyped(enabled) }
    }

    fun updateTtsSpeed(speed: Float) {
        viewModelScope.launch { settingsRepository.updateTtsSpeed(speed) }
    }

    fun updateTtsPitch(pitch: Float) {
        viewModelScope.launch { settingsRepository.updateTtsPitch(pitch) }
    }

    fun updateTtsVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.updateTtsVolume(volume) }
    }

    fun updateMuteMicDuringTts(mute: Boolean) {
        viewModelScope.launch { settingsRepository.updateMuteMicDuringTts(mute) }
    }

    fun updateDuckAudio(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateDuckAudio(enabled) }
    }

    fun updateTextScale(scale: Float) {
        viewModelScope.launch { settingsRepository.updateTextScale(scale) }
    }

    fun updateAudioDiagnostics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAudioDiagnostics(enabled) }
    }

    fun updateDiagOutputDir(dir: String) {
        viewModelScope.launch { settingsRepository.updateDiagOutputDir(dir) }
    }

    fun deleteSpeechModels() {
        viewModelScope.launch {
            modelDownloader.deleteAllModels()
            refreshStorage()
        }
    }

    fun clearHistory() {
        uiState.clearHistory()
    }

    fun completeOnboarding(source: String, target: String) {
        viewModelScope.launch {
            settingsRepository.updateLanguagePair(source, target)
            settingsRepository.setOnboardingComplete(true)
        }
    }

    fun resetWelcome() {
        viewModelScope.launch { settingsRepository.setOnboardingComplete(false) }
    }
}
