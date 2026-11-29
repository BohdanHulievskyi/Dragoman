package com.iliyabrook.dragoman.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.data.TranscriptSegment
import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders a typeset, shareable "postcard" of one translated moment.
 * Nothing is uploaded; the PNG is written to the app cache and handed to the
 * Android share sheet.
 */
object PostcardRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MARGIN = 84f

    private val paper = Color.parseColor("#F8F2E8")
    private val ink = Color.parseColor("#18222E")
    private val muted = Color.parseColor("#6E6259")
    private val coral = Color.parseColor("#E4572E")
    private val mint = Color.parseColor("#0F766E")
    private val line = Color.parseColor("#DDD1C1")

    fun render(context: Context, segment: TranscriptSegment): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(paper)

        val serif = ResourcesCompat.getFont(context, R.font.fraunces) ?: Typeface.SERIF
        val sans = ResourcesCompat.getFont(context, R.font.manrope) ?: Typeface.SANS_SERIF

        // A soft, off-centre wash of colour keeps the card from feeling flat.
        val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#12E4572E")
        }
        canvas.drawCircle(WIDTH - 80f, 150f, 330f, wash)
        canvas.drawCircle(60f, HEIGHT - 80f, 240f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F0F766E")
        })

        // Wordmark.
        val wordmark = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            setTextSize(26f)
            color = ink
        }
        canvas.drawText("DRAGOMAN", MARGIN, 118f, wordmark)

        val subtitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            setTextSize(20f)
            color = muted
        }
        canvas.drawText(context.getString(R.string.postcard_tagline), MARGIN, 154f, subtitle)

        // A small listening mark in the top right.
        drawMark(canvas)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = line
            strokeWidth = 2f
        }
        canvas.drawLine(MARGIN, 196f, WIDTH - MARGIN, 196f, linePaint)

        // Language pair.
        val pairPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            setTextSize(22f)
            color = coral
        }
        val pair = "${LanguageCatalog.nativeName(segment.sourceLanguage).uppercase(Locale.getDefault())}" +
            "   \u2192   " +
            LanguageCatalog.nativeName(segment.targetLanguage).uppercase(Locale.getDefault())
        canvas.drawText(pair, MARGIN, 254f, pairPaint)

        // Translation, sized to fit the available space.
        val translated = segment.translated?.takeIf { it.isNotBlank() } ?: segment.original
        val maxTextHeight = 650
        var textSize = 76
        var layout: StaticLayout
        while (true) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serif
                setTextSize(textSize.toFloat())
                color = ink
            }
            layout = layoutFor(translated, paint, maxTextHeight)
            if (layout.height <= maxTextHeight || textSize <= 34) break
            textSize -= 6
        }

        canvas.save()
        canvas.translate(MARGIN, 330f)
        layout.draw(canvas)
        canvas.restore()

        // Original line.
        if (segment.original.isNotBlank() && segment.translated != null) {
            val originalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(serif, Typeface.ITALIC)
                setTextSize(30f)
                color = muted
            }
            val originalLayout = layoutFor(
                segment.original,
                originalPaint,
                maxHeight = 180,
                maxLines = 3
            )
            canvas.save()
            canvas.translate(MARGIN, 1020f)
            canvas.drawRect(
                RectF(-18f, -4f, -10f, originalLayout.height.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coral }
            )
            canvas.translate(18f, 0f)
            originalLayout.draw(canvas)
            canvas.restore()
        }

        // Footer.
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            setTextSize(20f)
            color = muted
        }
        canvas.drawText(
            context.getString(R.string.postcard_footer),
            MARGIN,
            HEIGHT - 82f,
            footerPaint
        )
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            setTextSize(20f)
            color = muted
        }
        val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(segment.timestamp))
        val dateWidth = datePaint.measureText(date)
        canvas.drawText(date, WIDTH - MARGIN - dateWidth, HEIGHT - 82f, datePaint)

        // Little on-device badge.
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#140F766E") }
        canvas.drawRoundRect(
            RectF(MARGIN, HEIGHT - 150f, MARGIN + 226f, HEIGHT - 108f),
            22f, 22f, badgePaint
        )
        val badgeText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            setTextSize(17f)
            color = mint
        }
        canvas.drawText(
            context.getString(R.string.postcard_badge),
            MARGIN + 24f,
            HEIGHT - 121f,
            badgeText
        )

        return bitmap
    }

    fun save(context: Context, bitmap: Bitmap, id: Long): File {
        val dir = File(context.cacheDir, "postcards").apply { mkdirs() }
        val file = File(dir, "dragoman-$id.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    private fun layoutFor(
        text: String,
        paint: TextPaint,
        maxHeight: Int,
        maxLines: Int = 8,
    ): StaticLayout {
        val builder = StaticLayout.Builder.obtain(
            text,
            0,
            text.length,
            paint,
            (WIDTH - MARGIN * 2).toInt()
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.ANYRTL_LTR)
            .setLineSpacing(0f, 1f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
        return builder.build()
    }

    private fun drawMark(canvas: Canvas) {
        val cx = WIDTH - MARGIN - 34f
        val cy = 112f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            color = coral
        }
        canvas.drawCircle(cx, cy, 7f, Paint(paint).apply { style = Paint.Style.FILL })
        for (i in 1..3) {
            val radius = 10f + i * 15f
            val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            paint.color = if (i == 3) coral else Color.parseColor("#99E4572E")
            canvas.drawArc(rect, -52f, 104f, false, paint)
        }
    }
}
