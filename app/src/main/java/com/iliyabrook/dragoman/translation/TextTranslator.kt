package com.iliyabrook.dragoman.translation

import kotlinx.coroutines.flow.StateFlow

interface TextTranslator {
    /**
     * Makes sure the on-device models for this pair are available. Safe to
     * call repeatedly; implementations should cache the result.
     */
    suspend fun prepare(from: String, to: String): Result<Unit>

    /** Translates [text] from [from] to [to] entirely on this device. */
    suspend fun translate(text: String, from: String, to: String): Result<String>

    /** True when at least one language pair has been prepared successfully. */
    val isAvailable: StateFlow<Boolean>
}
