package com.iliyabrook.dragoman.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.data.TranslationState
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * A small, draggable bilingual subtitle band that floats above other apps.
 * It is intentionally a plain Android view: it must work in a service with no
 * Activity lifecycle and must stay cheap to update ten times a second.
 */
@Singleton
class SubtitleOverlayController @Inject constructor() {

    private val mainHandler = Handler(Looper.getMainLooper())

    private var windowManager: WindowManager? = null
    private var root: View? = null
    private var card: View? = null
    private var translatedView: TextView? = null
    private var originalView: TextView? = null
    private var statusView: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var onClose: (() -> Unit)? = null
    private var lastState: TranslationState? = null

    val isShowing: Boolean get() = root != null

    fun show(context: Context, onClose: () -> Unit): Boolean {
        if (root != null) return true
        if (!Settings.canDrawOverlays(context)) return false
        this.onClose = onClose

        val appContext = context.applicationContext
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val density = appContext.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val ink = Color.parseColor("#F20E1620")
        val cream = Color.parseColor("#FFF7EC")
        val coral = Color.parseColor("#FF7A59")
        val mint = Color.parseColor("#7DDCCB")

        val cardBackground = GradientDrawable().apply {
            setColor(ink)
            cornerRadius = dp(22).toFloat()
            setStroke(dp(1), Color.parseColor("#33FFFFFF"))
        }

        val rootLayout = FrameLayout(appContext).apply {
            setPadding(dp(16), 0, dp(16), 0)
            isClickable = false
        }

        val cardLayout = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground
            setPadding(dp(18), dp(12), dp(12), dp(14))
            elevation = dp(12).toFloat()
        }

        val header = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dot = View(appContext).apply {
            val dotBackground = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(coral)
            }
            background = dotBackground
        }
        header.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply {
            marginEnd = dp(8)
        })

        val brand = TextView(appContext).apply {
            text = appContext.getString(R.string.app_name).uppercase(java.util.Locale.ROOT)
            setTextColor(Color.parseColor("#B3FFF7EC"))
            textSize = 9f
            letterSpacing = 0.22f
            typeface = ResourcesCompat.getFont(appContext, R.font.manrope)?.let {
                Typeface.create(it, Typeface.BOLD)
            } ?: Typeface.DEFAULT_BOLD
        }
        header.addView(brand)

        statusView = TextView(appContext).apply {
            text = appContext.getString(R.string.overlay_live)
            setTextColor(mint)
            textSize = 9f
            letterSpacing = 0.18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, 0, 0)
        }
        header.addView(statusView)

        val spacer = View(appContext)
        header.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

        val close = TextView(appContext).apply {
            text = "\u00d7"
            setTextColor(Color.parseColor("#99FFF7EC"))
            textSize = 22f
            gravity = Gravity.CENTER
            contentDescription = appContext.getString(R.string.action_close_overlay)
            setOnClickListener {
                onClose()
                hide()
            }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(36), dp(30)))

        cardLayout.addView(header, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        translatedView = TextView(appContext).apply {
            text = appContext.getString(R.string.overlay_listening)
            setTextColor(cream)
            textSize = 20f
            maxLines = 3
            ellipsize = android.text.TextUtils.TruncateAt.END
            setLineSpacing(dp(2).toFloat(), 1.05f)
            typeface = ResourcesCompat.getFont(appContext, R.font.fraunces)
                ?: Typeface.SERIF
        }
        cardLayout.addView(translatedView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(3) })

        originalView = TextView(appContext).apply {
            text = ""
            setTextColor(Color.parseColor("#99FFF7EC"))
            textSize = 12f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setLineSpacing(dp(1).toFloat(), 1.0f)
        }
        cardLayout.addView(originalView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(3) })

        val accent = View(appContext).apply {
            val accentBackground = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(coral)
                cornerRadius = dp(2).toFloat()
            }
            background = accentBackground
        }
        rootLayout.addView(accent, FrameLayout.LayoutParams(
            dp(3),
            dp(110)
        ).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        })
        rootLayout.addView(cardLayout, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ))

        // Drag the whole band. A tap still reaches the close button.
        val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
        var initialY = 0
        var touchDownY = 0f
        var dragging = false
        cardLayout.setOnTouchListener { _, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = lp.y
                    touchDownY = event.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = event.rawY - touchDownY
                    if (abs(delta) > touchSlop) dragging = true
                    if (dragging) {
                        lp.y = (initialY + delta.toInt()).coerceAtLeast(0)
                        windowManager?.updateViewLayout(rootLayout, lp)
                    }
                    dragging
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging
                else -> false
            }
        }

        val displayMetrics = appContext.resources.displayMetrics
        val width = (displayMetrics.widthPixels - dp(32)).coerceAtLeast(dp(220))
        val layoutParams = WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = statusBarHeight(appContext) + dp(12)
        }
        params = layoutParams

        return try {
            wm.addView(rootLayout, layoutParams)
            root = rootLayout
            card = cardLayout
            lastState?.let { update(it) }
            true
        } catch (_: Exception) {
            root = null
            card = null
            false
        }
    }

    fun update(state: TranslationState) {
        lastState = state
        mainHandler.post {
            val context = root?.context ?: return@post
            val latest = state.latestSegment
            val translated = when {
                latest?.translated != null -> latest.translated
                latest?.failed == true -> context.getString(R.string.overlay_unavailable)
                state.isRunning -> context.getString(R.string.overlay_listening)
                else -> context.getString(R.string.overlay_ready_body)
            }
            translatedView?.text = translated
            originalView?.text = when {
                latest == null -> ""
                !latest.translated.isNullOrBlank() -> latest.original
                else -> latest.original
            }
            originalView?.visibility = if (originalView?.text.isNullOrBlank()) View.GONE else View.VISIBLE
            statusView?.text = when {
                state.isPaused -> context.getString(R.string.overlay_paused)
                state.isRunning -> context.getString(R.string.overlay_live)
                else -> context.getString(R.string.overlay_ready)
            }
            statusView?.setTextColor(
                if (state.isRunning && !state.isPaused) Color.parseColor("#7DDCCB")
                else Color.parseColor("#B3FFF7EC")
            )
            if (latest?.translated.isNullOrBlank() && state.partialText.isNotBlank()) {
                originalView?.text = state.partialText
                originalView?.visibility = View.VISIBLE
            }

            // Keep the band correctly sized after a rotation.
            val wm = windowManager ?: return@post
            val lp = params ?: return@post
            val density = context.resources.displayMetrics.density
            val expected = (context.resources.displayMetrics.widthPixels - (32 * density).toInt())
                .coerceAtLeast((220 * density).toInt())
            if (lp.width != expected) {
                lp.width = expected
                runCatching { wm.updateViewLayout(root, lp) }
            }
        }
    }

    fun hide() {
        mainHandler.post {
            val view = root ?: return@post
            runCatching { windowManager?.removeView(view) }
            root = null
            card = null
            translatedView = null
            originalView = null
            statusView = null
            params = null
            windowManager = null
            lastState = null
        }
    }

    private fun statusBarHeight(context: Context): Int {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else 0
    }
}
