package com.iliyabrook.dragoman.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.iliyabrook.dragoman.audio.AudioCaptureManager
import com.iliyabrook.dragoman.ui.theme.ThemeMode
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dragoman_settings")

data class AppSettings(
    val sourceLanguage: String = "en",
    val targetLanguage: String = "es",
    val audioSource: AudioCaptureManager.Source = AudioCaptureManager.Source.MICROPHONE,
    /** Speak translated lines aloud. */
    val autoSpeak: Boolean = true,
    /** Show the original line above the translation. */
    val showOriginalText: Boolean = true,
    /** Show words while the recognizer is still listening. */
    val showPartialText: Boolean = true,
    /** Float live subtitles over other apps. */
    val showOverlay: Boolean = false,
    /** Detect the language of typed text automatically. */
    val autoDetectTyped: Boolean = true,
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    /** TTS volume relative to the system stream volume (0.0–1.0). */
    val ttsVolume: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Caption text scale, 0.85–1.30. */
    val textScale: Float = 1.0f,
    val muteMicDuringTts: Boolean = true,
    /** Request audio focus with ducking so other apps lower their volume during TTS. */
    val duckAudio: Boolean = true,
    /** Record raw audio to WAV files for troubleshooting (off by default). */
    val audioDiagnostics: Boolean = false,
    /** Custom output directory for diagnostic WAV files (empty = default). */
    val diagOutputDir: String = "",
    val onboardingComplete: Boolean = false,
)

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_AUDIO_SOURCE = stringPreferencesKey("audio_source")
        private val KEY_SOURCE_LANG = stringPreferencesKey("source_language")
        private val KEY_TARGET_LANG = stringPreferencesKey("target_language")
        private val KEY_TTS_SPEED = floatPreferencesKey("tts_speed")
        private val KEY_TTS_PITCH = floatPreferencesKey("tts_pitch")
        private val KEY_TTS_VOLUME = floatPreferencesKey("tts_volume")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TEXT_SCALE = floatPreferencesKey("text_scale")
        private val KEY_SHOW_ORIGINAL = booleanPreferencesKey("show_original_text")
        private val KEY_SHOW_PARTIAL = booleanPreferencesKey("show_partial_text")
        private val KEY_SHOW_OVERLAY = booleanPreferencesKey("show_overlay")
        private val KEY_AUTO_DETECT = booleanPreferencesKey("auto_detect_typed")
        private val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        private val KEY_MUTE_MIC_DURING_TTS = booleanPreferencesKey("mute_mic_during_tts")
        private val KEY_DUCK_AUDIO = booleanPreferencesKey("duck_audio")
        private val KEY_AUDIO_DIAGNOSTICS = booleanPreferencesKey("audio_diagnostics")
        private val KEY_DIAG_OUTPUT_DIR = stringPreferencesKey("diag_output_dir")
        private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

        private fun defaultSource(): String =
            LanguageCatalog.defaultPair(Locale.getDefault()).first

        private fun defaultTarget(): String =
            LanguageCatalog.defaultPair(Locale.getDefault()).second
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            sourceLanguage = prefs[KEY_SOURCE_LANG]?.takeIf { LanguageCatalog.find(it) != null }
                ?: defaultSource(),
            targetLanguage = prefs[KEY_TARGET_LANG]?.takeIf { LanguageCatalog.find(it) != null }
                ?: defaultTarget(),
            audioSource = prefs[KEY_AUDIO_SOURCE]?.let {
                try {
                    AudioCaptureManager.Source.valueOf(it)
                } catch (_: Exception) {
                    AudioCaptureManager.Source.MICROPHONE
                }
            } ?: AudioCaptureManager.Source.MICROPHONE,
            autoSpeak = prefs[KEY_AUTO_SPEAK] ?: true,
            showOriginalText = prefs[KEY_SHOW_ORIGINAL] ?: true,
            showPartialText = prefs[KEY_SHOW_PARTIAL] ?: true,
            showOverlay = prefs[KEY_SHOW_OVERLAY] ?: false,
            autoDetectTyped = prefs[KEY_AUTO_DETECT] ?: true,
            ttsSpeed = prefs[KEY_TTS_SPEED] ?: 1.0f,
            ttsPitch = prefs[KEY_TTS_PITCH] ?: 1.0f,
            ttsVolume = prefs[KEY_TTS_VOLUME] ?: 1.0f,
            themeMode = prefs[KEY_THEME_MODE]?.let {
                try {
                    ThemeMode.valueOf(it)
                } catch (_: Exception) {
                    ThemeMode.SYSTEM
                }
            } ?: ThemeMode.SYSTEM,
            textScale = prefs[KEY_TEXT_SCALE] ?: 1.0f,
            muteMicDuringTts = prefs[KEY_MUTE_MIC_DURING_TTS] ?: true,
            duckAudio = prefs[KEY_DUCK_AUDIO] ?: true,
            audioDiagnostics = prefs[KEY_AUDIO_DIAGNOSTICS] ?: false,
            diagOutputDir = prefs[KEY_DIAG_OUTPUT_DIR] ?: "",
            onboardingComplete = prefs[KEY_ONBOARDING_COMPLETE] ?: false,
        )
    }

    suspend fun updateAudioSource(source: AudioCaptureManager.Source) {
        context.dataStore.edit { it[KEY_AUDIO_SOURCE] = source.name }
    }

    suspend fun updateSourceLanguage(lang: String) {
        context.dataStore.edit { it[KEY_SOURCE_LANG] = lang }
    }

    suspend fun updateTargetLanguage(lang: String) {
        context.dataStore.edit { it[KEY_TARGET_LANG] = lang }
    }

    suspend fun updateLanguagePair(source: String, target: String) {
        context.dataStore.edit {
            it[KEY_SOURCE_LANG] = source
            it[KEY_TARGET_LANG] = target
        }
    }

    suspend fun updateTtsSpeed(speed: Float) {
        context.dataStore.edit { it[KEY_TTS_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateTtsPitch(pitch: Float) {
        context.dataStore.edit { it[KEY_TTS_PITCH] = pitch.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateTtsVolume(volume: Float) {
        context.dataStore.edit { it[KEY_TTS_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun updateTextScale(scale: Float) {
        context.dataStore.edit { it[KEY_TEXT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun updateShowOriginalText(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_ORIGINAL] = show }
    }

    suspend fun updateShowPartialText(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_PARTIAL] = show }
    }

    suspend fun updateShowOverlay(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_OVERLAY] = show }
    }

    suspend fun updateAutoDetectTyped(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_DETECT] = enabled }
    }

    suspend fun updateAutoSpeak(auto: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_SPEAK] = auto }
    }

    suspend fun updateMuteMicDuringTts(mute: Boolean) {
        context.dataStore.edit { it[KEY_MUTE_MIC_DURING_TTS] = mute }
    }

    suspend fun updateDuckAudio(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DUCK_AUDIO] = enabled }
    }

    suspend fun updateAudioDiagnostics(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUDIO_DIAGNOSTICS] = enabled }
    }

    suspend fun updateDiagOutputDir(dir: String) {
        context.dataStore.edit { it[KEY_DIAG_OUTPUT_DIR] = dir }
    }

    suspend fun setOnboardingComplete(complete: Boolean = true) {
        context.dataStore.edit { it[KEY_ONBOARDING_COMPLETE] = complete }
    }
}
