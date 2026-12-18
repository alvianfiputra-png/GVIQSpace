package com.gviq.space.session

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.gviq.space.R
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.Prefs
import com.gviq.space.i18n.Strings
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

data class OverlayData(
    val tempC: Float?,
    val gpu: Int?,
    val fps: Int?,
    val battery: Int?,
    val charging: Boolean,
    val ramFreeGb: Float?,
    val clock: String,
)

/**
 * Overlay performa bergaya GVIQ Space (View biasa, sangat ringan).
 * - Default di tengah atas, baik landscape maupun potret.
 * - Bisa digeser bebas saat disentuh; begitu dilepas, otomatis menempel ke tengah atas atau tengah bawah
 *   (dilepas di area samping akan dipindah ke atas atau bawah terdekat).
 * - Tombol "−" menyembunyikan overlay menjadi ikon kecil; ketuk ikon untuk menampilkannya lagi.
 */
class OverlayController(private val context: Context, private val prefs: Prefs) {

    private val wm = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    private var root: FrameLayout? = null
    private var pill: LinearLayout? = null
    private var mini: ImageView? = null
    private val itemViews = LinkedHashMap<OverlayItem, TextView>()
    private lateinit var params: WindowManager.LayoutParams

    private var strings = Strings(prefs.settings.value.language)
    private var collapsed = false
    private var dragging = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var animator: ValueAnimator? = null

    private fun dp(v: Int): Int = (v * density).roundToInt()

    private val touchListener = View.OnTouchListener { _, ev -> onTouch(ev) }

    private val layoutListener = View.OnLayoutChangeListener { _, nl, nt, nr, nb, ol, ot, orr, ob ->
        val changed = (nr - nl) != (orr - ol) || (nb - nt) != (ob - ot)
        if (changed && !dragging && animator?.isRunning != true) {
            root?.post { place(animated = false, byCenter = false) }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (root != null) return
        val settings = prefs.settings.value
        strings = Strings(settings.language)
        collapsed = settings.overlayCollapsed

        val container = FrameLayout(context)

        val pillView = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(5), dp(4), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#E60A1628"))
                setStroke(dp(1), Color.parseColor("#44FFFFFF"))
            }
        }

        val bolt = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_bolt)
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(16)).apply { marginEnd = dp(8) }
        }
        pillView.addView(bolt)

        itemViews.clear()
        for (item in OverlayItem.values()) {
            if (item !in settings.overlayItems) continue
            val tv = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 12f
                setSingleLine(true)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = dp(10) }
            }
            itemViews[item] = tv
            pillView.addView(tv)
        }

        val hideButton = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_minimize)
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = strings.overlayHide
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            setOnClickListener { setCollapsed(true) }
        }
        pillView.addView(hideButton)

        val miniView = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_bolt)
            setPadding(dp(9), dp(9), dp(9), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60A1628"))
                setStroke(dp(1), Color.parseColor("#444FC3F7"))
            }
            layoutParams = FrameLayout.LayoutParams(dp(38), dp(38))
        }

        container.addView(pillView)
        container.addView(miniView)
        pill = pillView
        mini = miniView
        root = container
        applyCollapsed()

        container.alpha = 0f
        container.setOnTouchListener(touchListener)
        container.addOnLayoutChangeListener(layoutListener)

        params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        try {
            wm.addView(container, params)
        } catch (e: Exception) {
            root = null
            return
        }
        container.post {
            place(animated = false, byCenter = false)
            container.animate().alpha(1f).setDuration(200).start()
        }
    }

    fun hide() {
        animator?.cancel()
        val r = root ?: return
        try {
            wm.removeView(r)
        } catch (e: Exception) {
            // sudah dilepas
        }
        root = null
        pill = null
        mini = null
        itemViews.clear()
    }

    fun destroy() = hide()

    /** Dipanggil saat layar berputar (potret/lanskap). */
    fun reposition() {
        root?.post { place(animated = false, byCenter = false) }
    }

    fun render(d: OverlayData) {
        if (root == null) return
        val tempText = d.tempC?.let { "${it.roundToInt()}°" } ?: "—"
        itemViews[OverlayItem.TEMP]?.text = labelValue(strings.overlayTemp, tempText, tempColor(d.tempC))
        itemViews[OverlayItem.FPS]?.text = labelValue("FPS", d.fps?.toString() ?: "—")
        itemViews[OverlayItem.GPU]?.text = labelValue("GPU", d.gpu?.let { "$it%" } ?: "—")
        itemViews[OverlayItem.BATTERY]?.text =
            labelValue(if (d.charging) "BAT+" else "BAT", d.battery?.let { "$it%" } ?: "—")
        itemViews[OverlayItem.RAM]?.text =
            labelValue("RAM", d.ramFreeGb?.let { String.format(Locale.US, "%.1fG", it) } ?: "—")
        itemViews[OverlayItem.CLOCK]?.text = d.clock
    }

    // ---- tampilan ----

    private fun tempColor(c: Float?): Int = when {
        c == null -> Color.WHITE
        c >= 45f -> Color.parseColor("#FF5252")
        c >= 40f -> Color.parseColor("#FFB74D")
        else -> Color.parseColor("#69F0AE")
    }

    private fun labelValue(label: String, value: String, valueColor: Int = Color.WHITE): CharSequence {
        val sb = SpannableStringBuilder()
        sb.append(label).append(' ')
        sb.setSpan(ForegroundColorSpan(Color.parseColor("#9DB4D0")), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(RelativeSizeSpan(0.82f), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val start = sb.length
        sb.append(value)
        sb.setSpan(ForegroundColorSpan(valueColor), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }

    private fun setCollapsed(value: Boolean) {
        collapsed = value
        prefs.update { it.copy(overlayCollapsed = value) }
        applyCollapsed()
        root?.post { place(animated = false, byCenter = false) }
    }

    private fun applyCollapsed() {
        pill?.visibility = if (collapsed) View.GONE else View.VISIBLE
        mini?.visibility = if (collapsed) View.VISIBLE else View.GONE
    }

    // ---- sentuhan dan posisi ----

    private fun onTouch(ev: MotionEvent): Boolean {
        val r = root ?: return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                animator?.cancel()
                downRawX = ev.rawX
                downRawY = ev.rawY
                startX = params.x
                startY = params.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downRawX
                val dy = ev.rawY - downRawY
                if (!dragging && hypot(dx, dy) > slop) dragging = true
                if (dragging) {
                    params.x = (startX + dx).roundToInt()
                    params.y = (startY + dy).roundToInt()
                    update(r)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    place(animated = true, byCenter = true)
                } else if (collapsed && ev.actionMasked == MotionEvent.ACTION_UP) {
                    setCollapsed(false)
                }
            }
        }
        return true
    }

    private fun update(r: View) {
        try {
            wm.updateViewLayout(r, params)
        } catch (e: Exception) {
            // view belum atau sudah tidak terpasang
        }
    }

    /** Menempel ke tengah atas atau tengah bawah. byCenter = true: pilih sisi terdekat dari posisi saat ini. */
    private fun place(animated: Boolean, byCenter: Boolean) {
        val r = root ?: return
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
        )
        val w = if (r.width > 0) r.width else r.measuredWidth
        val h = if (r.height > 0) r.height else r.measuredHeight
        val margin = dp(6)

        val topY = insets.top + margin
        val bottomY = maxOf(topY, bounds.height() - h - insets.bottom - margin)
        val atTop = if (byCenter) (params.y + h / 2) < bounds.height() / 2 else prefs.settings.value.overlayAtTop
        if (byCenter) prefs.update { it.copy(overlayAtTop = atTop) }

        val targetX = (bounds.width() - w) / 2
        val targetY = if (atTop) topY else bottomY

        animator?.cancel()
        if (!animated) {
            params.x = targetX
            params.y = targetY
            update(r)
            return
        }
        val fromX = params.x
        val fromY = params.y
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220
            addUpdateListener {
                val t = it.animatedValue as Float
                params.x = (fromX + (targetX - fromX) * t).roundToInt()
                params.y = (fromY + (targetY - fromY) * t).roundToInt()
                update(r)
            }
            start()
        }
    }
}
