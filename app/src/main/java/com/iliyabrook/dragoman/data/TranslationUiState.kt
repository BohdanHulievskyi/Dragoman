package com.iliyabrook.dragoman.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

data class TranscriptSegment(
    val id: Long,
    val original: String,
    val translated: String? = null,
    val sourceLanguage: String,
    val targetLanguage: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isTyped: Boolean = false,
    val failed: Boolean = false,
)

data class UiError(
    val id: Long = System.nanoTime(),
    val message: String,
)

data class TranslationState(
    val isStarting: Boolean = false,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val partialText: String = "",
    val segments: List<TranscriptSegment> = emptyList(),
    val error: UiError? = null,
    val startedAt: Long? = null,
) {
    val latestSegment: TranscriptSegment? get() = segments.lastOrNull()
    val hasSession: Boolean get() = segments.isNotEmpty()
}

/**
 * Shared, observable state of the live translation session. The foreground
 * service writes; Compose and the floating subtitle overlay read.
 */
@Singleton
class TranslationUiState @Inject constructor() {

    private companion object {
        const val MAX_SEGMENTS = 120
    }

    private val _state = MutableStateFlow(TranslationState())
    val state: StateFlow<TranslationState> = _state.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val typedId = AtomicLong(-1L)

    fun setStarting(starting: Boolean) {
        _state.update { it.copy(isStarting = starting) }
    }

    fun setRunning(running: Boolean) {
        _state.update {
            it.copy(
                isRunning = running,
                isStarting = if (running) false else it.isStarting,
                isPaused = if (running) it.isPaused else false,
                partialText = if (running) it.partialText else "",
                startedAt = if (running) System.currentTimeMillis() else null,
            )
        }
        if (!running) _audioLevel.value = 0f
    }

    fun setPaused(paused: Boolean) {
        _state.update { it.copy(isPaused = paused) }
        if (paused) _audioLevel.value = 0f
    }

    fun updatePartial(text: String) {
        _state.update { it.copy(partialText = text) }
    }

    fun setAudioLevel(level: Float) {
        _audioLevel.value = level.coerceIn(0f, 1f)
    }

    /**
     * Appends a finalized source segment. [id] is supplied by the service so
     * translation results can be matched back even when they arrive out of
     * order. Typed input uses the helper below.
     */
    fun addSegment(
        id: Long,
        original: String,
        sourceLanguage: String,
        targetLanguage: String,
        isTyped: Boolean = false,
    ): Long {
        val segment = TranscriptSegment(
            id = id,
            original = original.trim(),
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage,
            isTyped = isTyped,
        )
        _state.update { current ->
            current.copy(
                segments = (current.segments + segment).takeLast(MAX_SEGMENTS),
                partialText = if (isTyped) current.partialText else "",
            )
        }
        return id
    }

    fun addTypedSegment(original: String, source: String, target: String): Long {
        val id = typedId.getAndDecrement()
        return addSegment(id, original, source, target, isTyped = true)
    }

    fun setTranslation(id: Long, translated: String) {
        _state.update { current ->
            current.copy(
                segments = current.segments.map {
                    if (it.id == id) it.copy(translated = translated, failed = false) else it
                }
            )
        }
    }

    fun markFailed(id: Long) {
        _state.update { current ->
            current.copy(
                segments = current.segments.map {
                    if (it.id == id) it.copy(failed = true) else it
                }
            )
        }
    }

    fun setError(message: String?) {
        _state.update {
            it.copy(
                error = message?.let { text -> UiError(message = text) },
                isStarting = if (message != null) false else it.isStarting,
            )
        }
    }

    fun clearError(id: Long? = null) {
        _state.update { current ->
            if (id == null || current.error?.id == id) current.copy(error = null) else current
        }
    }

    fun clearSession() {
        _state.value = TranslationState()
        _audioLevel.value = 0f
    }

    fun clearHistory() {
        _state.update {
            it.copy(
                segments = emptyList(),
                partialText = "",
                error = null,
            )
        }
    }
}
