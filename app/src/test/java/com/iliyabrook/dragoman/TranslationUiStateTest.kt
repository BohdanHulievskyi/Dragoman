package com.iliyabrook.dragoman

import com.iliyabrook.dragoman.data.TranslationUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationUiStateTest {

    @Test
    fun translationCanArriveOutOfOrder() {
        val state = TranslationUiState()
        state.addSegment(0, "one", "en", "es")
        state.addSegment(1, "two", "en", "es")
        state.setTranslation(1, "dos")
        state.setTranslation(0, "uno")

        val segments = state.state.value.segments
        assertEquals("one", segments[0].original)
        assertEquals("uno", segments[0].translated)
        assertEquals("two", segments[1].original)
        assertEquals("dos", segments[1].translated)
    }

    @Test
    fun failedSegmentIsMarkedButOriginalRemains() {
        val state = TranslationUiState()
        state.addSegment(3, "hello", "en", "fr")
        state.markFailed(3)
        val segment = state.state.value.segments.single()
        assertTrue(segment.failed)
        assertEquals("hello", segment.original)
        assertNull(segment.translated)
    }

    @Test
    fun startingAndRunningStateIsConsistent() {
        val state = TranslationUiState()
        state.setStarting(true)
        assertTrue(state.state.value.isStarting)
        state.setRunning(true)
        assertTrue(state.state.value.isRunning)
        assertFalse(state.state.value.isStarting)
        assertNotNull(state.state.value.startedAt)
        state.setRunning(false)
        assertFalse(state.state.value.isRunning)
        assertNull(state.state.value.startedAt)
    }

    @Test
    fun clearHistoryKeepsTheServiceState() {
        val state = TranslationUiState()
        state.setRunning(true)
        state.addSegment(0, "one", "en", "es")
        state.clearHistory()
        assertTrue(state.state.value.segments.isEmpty())
        assertTrue(state.state.value.isRunning)
    }

    @Test
    fun errorHasAChangingId() {
        val state = TranslationUiState()
        state.setError("first")
        val first = state.state.value.error
        state.clearError()
        state.setError("second")
        val second = state.state.value.error
        assertNotNull(first)
        assertNotNull(second)
        assertTrue(first!!.id != second!!.id)
    }
}
