package com.iliyabrook.dragoman.translation

import android.content.Context
import android.util.LruCache
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class TranslationError {
    UNSUPPORTED_LANGUAGE,
    PLAY_SERVICES_UNAVAILABLE,
    MODEL_DOWNLOAD_FAILED,
    MODEL_MISSING,
    NETWORK,
    UNKNOWN,
}

class TranslationException(
    val reason: TranslationError,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message ?: reason.name, cause)

/**
 * Google ML Kit translation, bundled and on-device.
 *
 * The first request for a pair downloads two small models (usually ~30 MB
 * each) from Google. After that the pair works with no network and no text
 * ever leaving the phone.
 */
@Singleton
class MlKitTranslator @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : TextTranslator {

    private companion object {
        const val CACHE_SIZE = 300
    }

    private val _isAvailable = MutableStateFlow(false)
    override val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private val clients = ConcurrentHashMap<String, Translator>()
    private val preparedPairs = ConcurrentHashMap.newKeySet<String>()
    private val cache = LruCache<String, String>(CACHE_SIZE)

    private val downloadConditions = DownloadConditions.Builder().build()

    override suspend fun prepare(from: String, to: String): Result<Unit> {
        val source = LanguageCatalog.normalize(from)
        val target = LanguageCatalog.normalize(to)
        if (source == target) return Result.success(Unit)

        val pair = "$source|$target"
        if (preparedPairs.contains(pair)) return Result.success(Unit)

        val playServices = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context)
        if (playServices != ConnectionResult.SUCCESS) {
            return Result.failure(
                TranslationException(
                    TranslationError.PLAY_SERVICES_UNAVAILABLE,
                    "Google Play services is required for on-device translation models."
                )
            )
        }

        val translator = try {
            clientFor(source, target) ?: return Result.failure(
                TranslationException(
                    TranslationError.UNSUPPORTED_LANGUAGE,
                    "Translation from $source to $target is not supported."
                )
            )
        } catch (e: Exception) {
            return Result.failure(
                TranslationException(TranslationError.UNKNOWN, e.message, e)
            )
        }

        return try {
            translator.downloadModelIfNeeded(downloadConditions).await()
            preparedPairs.add(pair)
            _isAvailable.value = true
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e.toTranslationException())
        }
    }

    override suspend fun translate(text: String, from: String, to: String): Result<String> {
        if (text.isBlank()) return Result.success("")
        val source = LanguageCatalog.normalize(from)
        val target = LanguageCatalog.normalize(to)
        if (source == target) return Result.success(text)

        val pair = "$source|$target"
        val cacheKey = "$pair|$text"
        cache.get(cacheKey)?.let { return Result.success(it) }

        prepare(source, target).onFailure { return Result.failure(it) }

        val translator = clientFor(source, target) ?: return Result.failure(
            TranslationException(
                TranslationError.UNSUPPORTED_LANGUAGE,
                "Translation from $source to $target is not supported."
            )
        )

        return try {
            val translated = translator.translate(text).await().trim()
            if (translated.isNotEmpty()) {
                cache.put(cacheKey, translated)
                _isAvailable.value = true
                Result.success(translated)
            } else {
                Result.failure(
                    TranslationException(TranslationError.UNKNOWN, "Empty translation")
                )
            }
        } catch (e: Exception) {
            Result.failure(e.toTranslationException())
        }
    }

    /**
     * True when this pair has already been downloaded and is ready for
     * offline use. Does not hit the network.
     */
    fun isPairPrepared(from: String, to: String): Boolean =
        preparedPairs.contains(
            "${LanguageCatalog.normalize(from)}|${LanguageCatalog.normalize(to)}"
        )

    fun release() {
        clients.values.forEach { runCatching { it.close() } }
        clients.clear()
        preparedPairs.clear()
        cache.evictAll()
        _isAvailable.value = false
    }

    private fun clientFor(from: String, to: String): Translator? {
        val source = TranslateLanguage.fromLanguageTag(LanguageCatalog.mlKitCode(from))
            ?: return null
        val target = TranslateLanguage.fromLanguageTag(LanguageCatalog.mlKitCode(to))
            ?: return null
        val pair = "$from|$to"
        return clients.getOrPut(pair) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(target)
                    .build()
            )
        }
    }

    private fun Throwable.toTranslationException(): TranslationException {
        val code = (this as? MlKitException)?.errorCode
        val reason = when (code) {
            MlKitException.NOT_FOUND -> TranslationError.MODEL_MISSING
            MlKitException.UNAVAILABLE,
            MlKitException.DEADLINE_EXCEEDED,
            MlKitException.RESOURCE_EXHAUSTED,
            -> TranslationError.NETWORK
            else -> TranslationError.UNKNOWN
        }
        return TranslationException(reason, message, this)
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> continuation.resume(result) }
    addOnFailureListener { error -> continuation.resumeWithException(error) }
    addOnCanceledListener { continuation.cancel() }
}
