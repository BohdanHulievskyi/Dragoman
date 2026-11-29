package com.iliyabrook.dragoman.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Downloads [url] into [targetFile] through a temp file. Interrupted
 * downloads resume with an HTTP Range request the next time the app tries.
 */
fun downloadToFile(
    client: OkHttpClient,
    url: String,
    targetFile: File,
    onProgress: (bytesDownloaded: Long) -> Unit = {},
) {
    val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
    var existingBytes = if (tempFile.exists()) tempFile.length() else 0L

    fun request(rangeStart: Long, allowRetry: Boolean) {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Dragoman/1.0 (Android)")
        if (rangeStart > 0) builder.header("Range", "bytes=$rangeStart-")

        client.newCall(builder.build()).execute().use { response ->
            if (response.code == 416 && allowRetry) {
                // The partial file is stale. Start over once.
                tempFile.delete()
                request(0, allowRetry = false)
                return
            }
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} while downloading ${targetFile.name}")
            }

            val append = response.code == 206 && rangeStart > 0
            if (!append) existingBytes = 0L
            val body = response.body
            val expected = body.contentLength()
            var written = if (append) existingBytes else 0L

            FileOutputStream(tempFile, append).use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written)
                    }
                }
            }

            if (expected > 0 && written < expected + (if (append) existingBytes else 0L)) {
                throw IOException("Incomplete download for ${targetFile.name}")
            }
        }
    }

    request(existingBytes, allowRetry = true)

    if (tempFile.length() <= 0L) {
        throw IOException("Downloaded file is empty: ${targetFile.name}")
    }

    if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
    }
}
