package com.iliyabrook.dragoman.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.data.TranscriptSegment
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareUtils {

    fun copy(context: Context, text: String, label: String = "Dragoman") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, text: String, subject: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        }
        launchChooser(context, intent)
    }

    fun shareTranscript(context: Context, segments: List<TranscriptSegment>) {
        if (segments.isEmpty()) return
        val time = SimpleDateFormat("HH:mm", Locale.getDefault())
        val body = buildString {
            appendLine(context.getString(R.string.transcript_header))
            appendLine()
            segments.forEach { segment ->
                val stamp = time.format(Date(segment.timestamp))
                appendLine("$stamp  ${LanguageCatalog.englishName(segment.sourceLanguage)}")
                appendLine(segment.original)
                segment.translated?.let {
                    appendLine("  \u2192  $it")
                }
                appendLine()
            }
            append(context.getString(R.string.transcript_footer))
        }
        shareText(context, body, context.getString(R.string.transcript_share_subject))
    }

    fun sharePostcard(context: Context, segment: TranscriptSegment) {
        val bitmap = PostcardRenderer.render(context, segment)
        val file = PostcardRenderer.save(context, bitmap, segment.id)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchChooser(context, intent)
    }

    fun openTtsSettings(context: Context) {
        val intent = Intent("com.android.settings.TTS_SETTINGS")
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    fun openAppStore(context: Context, packageName: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        try {
            context.startActivity(market)
        } catch (_: Exception) {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                )
            )
        }
    }

    fun shareApp(context: Context, packageName: String) {
        shareText(
            context,
            context.getString(R.string.share_app_text, packageName),
            context.getString(R.string.app_name)
        )
    }

    private fun launchChooser(context: Context, intent: Intent) {
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_chooser_title))
        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
