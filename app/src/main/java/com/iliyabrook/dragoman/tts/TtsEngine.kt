package com.iliyabrook.dragoman.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

/**
 * A small, quiet voice for translations.
 *
 * Every line is spoken in order. TTS uses USAGE_ASSISTANT, which Android
 * excludes from playback capture, so the recognizer never hears the app's own
 * translated voice when listening to system audio.
 */
@Singleton
class TtsEngine @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private companion object {
        const val TAG = "TtsEngine"
        const val UTTERANCE_TIMEOUT_MS = 30_000L
        val SENTENCE_SPLIT_REGEX = Regex("""(?<=[.!?])\s+""")
    }

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isLanguageAvailable = MutableStateFlow(true)
    val isLanguageAvailable: StateFlow<Boolean> = _isLanguageAvailable.asStateFlow()

    private val _currentLocale = MutableStateFlow<Locale?>(null)
    val currentLocale: StateFlow<Locale?> = _currentLocale.asStateFlow()

    private var tts: TextToSpeech? = null
    private var desiredLocale: Locale = Locale.US
    private val utteranceId = AtomicInteger(0)
    private var currentDeferred: CompletableDeferred<Unit>? = null
    private val pendingUtterances = AtomicInteger(0)

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var volume = 1.0f
    private var speechRate = 1.0f
    private var pitch = 1.0f
    private var duckingEnabled = true
    private var audioFocusRequest: AudioFocusRequest? = null

    private val speechQueue = Channel<SpeechItem>(Channel.UNLIMITED)
    private var queueScope: CoroutineScope? = null

    private data class SpeechItem(val text: String, val locale: Locale)

    fun initialize(locale: Locale = Locale.US) {
        desiredLocale = locale
        if (tts != null) {
            applyLocale(locale)
            applySettings()
            _isInitialized.value = true
            startQueueProcessorIfNeeded()
            return
        }

        tts = TextToSpeech(context) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        requestAudioFocus()
                    }

                    override fun onDone(utteranceId: String?) {
                        completeUtterance()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        completeUtterance()
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.e(TAG, "TTS error: $errorCode")
                        completeUtterance()
                    }
                })
                applyLocale(desiredLocale)
                applySettings()
                _isInitialized.value = true
                startQueueProcessorIfNeeded()
                Log.i(TAG, "TTS ready for $desiredLocale (language available=$_isLanguageAvailable)")
            } else {
                Log.e(TAG, "TTS initialization failed: $status")
                _isInitialized.value = false
                _isLanguageAvailable.value = false
            }
        }
    }

    /** Switches the voice without recreating the engine. */
    fun setLanguage(code: String) {
        desiredLocale = LanguageCatalog.ttsLocale(code)
        if (tts != null) {
            applyLocale(desiredLocale)
        }
    }

    private fun applyLocale(locale: Locale) {
        val result = try {
            tts?.setLanguage(locale)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }
        _currentLocale.value = locale
        _isLanguageAvailable.value = result != null &&
            result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED &&
            result != TextToSpeech.ERROR
        Log.i(TAG, "TTS locale=$locale result=$result available=$_isLanguageAvailable")
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (!_isInitialized.value || !_isLanguageAvailable.value) return
        val locale = _currentLocale.value ?: desiredLocale
        for (sentence in splitIntoSentences(text)) {
            pendingUtterances.incrementAndGet()
            if (speechQueue.trySend(SpeechItem(sentence, locale)).isFailure) {
                pendingUtterances.decrementAndGet()
            }
        }
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
        pendingUtterances.set(0)
        currentDeferred?.complete(Unit)
        while (speechQueue.tryReceive().isSuccess) { /* drain */ }
        releaseAudioFocus()
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
        tts?.setSpeechRate(speechRate)
    }

    fun setPitch(value: Float) {
        pitch = value.coerceIn(0.5f, 2.0f)
        tts?.setPitch(pitch)
    }

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
    }

    fun setDuckingEnabled(enabled: Boolean) {
        duckingEnabled = enabled
        if (!enabled) releaseAudioFocus()
    }

    fun release() {
        stop()
        queueScope?.cancel()
        queueScope = null
        tts?.shutdown()
        tts = null
        _isInitialized.value = false
        _isLanguageAvailable.value = true
        _currentLocale.value = null
    }

    private fun applySettings() {
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(pitch)
    }

    private fun completeUtterance() {
        _isSpeaking.value = false
        currentDeferred?.complete(Unit)
        currentDeferred = null
        val left = pendingUtterances.updateAndGet { max(0, it - 1) }
        if (left == 0) releaseAudioFocus()
    }

    private fun startQueueProcessorIfNeeded() {
        if (queueScope != null) return
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        queueScope = scope
        scope.launch {
            for (item in speechQueue) {
                speakAndWait(item)
            }
        }
    }

    private suspend fun speakAndWait(item: SpeechItem) {
        val engine = tts ?: return
        if (!_isLanguageAvailable.value) return
        val id = "dragoman_${utteranceId.getAndIncrement()}"
        val deferred = CompletableDeferred<Unit>()
        currentDeferred = deferred
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
        }
        engine.speak(item.text, TextToSpeech.QUEUE_ADD, params, id)
        withTimeoutOrNull(UTTERANCE_TIMEOUT_MS.milliseconds) {
            deferred.await()
        } ?: run {
            Log.w(TAG, "TTS utterance timed out: $id")
            completeUtterance()
        }
    }

    private fun requestAudioFocus() {
        if (!duckingEnabled || audioFocusRequest != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
        val result = audioManager.requestAudioFocus(request)
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            audioFocusRequest = request
        }
    }

    private fun releaseAudioFocus() {
        audioFocusRequest?.let {
            audioManager.abandonAudioFocusRequest(it)
            audioFocusRequest = null
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        val sentences = SENTENCE_SPLIT_REGEX.split(text)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return sentences.ifEmpty { listOf(text) }
    }
}
