package com.iliyabrook.dragoman.translation

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DetectedLanguage(
    val code: String,
    val confidence: Float,
)

/**
 * On-device language identification for typed text and for the "auto" source
 * option. Never sends text to a server.
 */
@Singleton
class LanguageDetector @Inject constructor() {

    private val client = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(0.30f)
            .build()
    )

    suspend fun detect(text: String): DetectedLanguage? {
        if (text.trim().length < 3) return null
        return try {
            val result = client.identifyLanguage(text).await()
            val code = LanguageCatalog.normalize(result)
            val language = LanguageCatalog.find(code) ?: return null
            DetectedLanguage(language.code, 1f)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun detectPossible(text: String): List<DetectedLanguage> {
        if (text.trim().length < 3) return emptyList()
        return try {
            client.identifyPossibleLanguages(text).await()
                .mapNotNull { identified ->
                    val code = LanguageCatalog.normalize(identified.languageTag)
                    val language = LanguageCatalog.find(code) ?: return@mapNotNull null
                    DetectedLanguage(language.code, identified.confidence)
                }
                .distinctBy { it.code }
                .take(3)
        } catch (_: Exception) {
            emptyList()
        }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    addOnCanceledListener { continuation.cancel() }
}
