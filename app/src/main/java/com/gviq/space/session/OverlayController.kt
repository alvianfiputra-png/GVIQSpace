package com.gviq.space.session

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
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
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.gviq.space.MainActivity
import com.gviq.space.R
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.OverlayScale
import com.gviq.space.data.Prefs
import com.gviq.space.i18n.Strings
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

data class OverlayData(
    val tempC: Float?,
    val tempSource: String,
    val tempWarningC: Int,
    val gpu: Int?,
    val gpuClockMhz: Int?,
    val fps: Int?,
    val refreshHz: Int,
    val battery: Int?,
    val charging: Boolean,
    val ramFreeGb: Float?,
    val sessionMs: Long,
    val clock: String,
)

/**
 * Overlay performa bergaya GVIQ Space (View biasa, sangat ringan & akurat).
 * - Mode penuh: pill metrik (SUHU, FPS, GPU, BAT, RAM, JAM) + tombol ciutkan.
 * - Mode ciut: ikon bolt kecil; ketuk untuk membuka **Mini Panel Cepat** (timer sesi,
 *   tombol tampilkan pill, dan tombol kembali ke GVIQ Space).
 */
class OverlayController(private val context: Context, private val prefs: Prefs) {

    private enum class Mode { PILL, MINI, DRAWER }

    private val wm = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    private var root: FrameLayout? = null
    private var pill: LinearLayout? = null
    private var mini: ImageView? = null
    private var drawer: LinearLayout? = null
    private var drawerTimer: TextView? = null
    private var pillBg: GradientDrawable? = null
    private val itemViews = LinkedHashMap<OverlayItem, TextView>()
    private lateinit var params: WindowManager.LayoutParams

    private var strings = Strings(prefs.settings.value.language)
    private var mode = Mode.PILL
    private var dragging = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var startX = 0
    private var startY = 0
    private var animator: ValueAnimator? = null
    private var lastData: OverlayData? = null
    private var lastOverheat = false

    private fun dp(v: Float): Int = (v * density).roundToInt()

    private fun bgColor(opacityPct: Int, overheat: Boolean): Int {
        val alpha = (opacityPct.coerceIn(40, 100) * 255 / 100)
        val rgb = if (overheat) 0x2E0E14 else 0x071222
        return (alpha shl 24) or rgb
    }

    private fun strokeColor(overheat: Boolean): Int =
        if (overheat) Color.parseColor("#CCFF5252") else Color.parseColor("#4D4FC3F7")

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
        mode = if (settings.overlayCollapsed) Mode.MINI else Mode.PILL

        val container = FrameLayout(context)
        val pillView = buildPill(settings.overlayItems, settings.overlayOpacity, settings.overlayScale)
        val miniSize = dp(38f * settings.overlayScale.factor)
        val miniPad = dp(9f * settings.overlayScale.factor)
        val miniView = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_bolt)
            setPadding(miniPad, miniPad, miniPad, miniPad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(bgColor(settings.overlayOpacity, false))
                setStroke(dp(1f), Color.parseColor("#774FC3F7"))
            }
            layoutParams = FrameLayout.LayoutParams(miniSize, miniSize)
        }
        val drawerView = buildDrawer(settings.overlayOpacity)

        container.addView(pillView)
        container.addView(miniView)
        container.addView(drawerView)
        pill = pillView
        mini = miniView
        drawer = drawerView
        root = container
        applyMode()

        container.alpha = 0f
        container.setOnTouchListener(touchListener)
        container.addOnLayoutChangeListener(layoutListener)

        params = WindowManager.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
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

    fun rebuild() {
        val container = root ?: run {
            show()
            return
        }
        val settings = prefs.settings.value
        strings = Strings(settings.language)
        pill?.let { container.removeView(it) }
        drawer?.let { container.removeView(it) }
        val newPill = buildPill(settings.overlayItems, settings.overlayOpacity, settings.overlayScale)
        val newDrawer = buildDrawer(settings.overlayOpacity)
        container.addView(newPill, 0)
        container.addView(newDrawer)
        pill = newPill
        drawer = newDrawer
        applyMode()
        lastData?.let { render(it) }
        container.post { place(animated = false, byCenter = false) }
    }

    private fun buildDrawer(opacityPct: Int): LinearLayout {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(6f), dp(8f), dp(6f))
            background = GradientDrawable().apply {
                cornerRadius = dp(20f).toFloat()
                setColor(bgColor(maxOf(opacityPct, 82), false))
                setStroke(dp(1f), Color.parseColor("#664FC3F7"))
            }
        }

        val timer = TextView(context).apply {
            setTextColor(Color.parseColor("#4FC3F7"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            text = "00:00"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = dp(10f) }
        }
        drawerTimer = timer
        panel.addView(timer)

        panel.addView(drawerActionButton("HUD") {
            setMode(Mode.PILL, persistCollapsed = true, collapsedVal = false)
        })
        panel.addView(drawerActionButton("HOME") {
            setMode(Mode.MINI, persistCollapsed = false, collapsedVal = true)
            runCatching {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                )
            }
        })
        panel.addView(drawerActionButton("×") {
            setMode(Mode.MINI, persistCollapsed = true, collapsedVal = true)
        })

        return panel
    }

    private fun drawerActionButton(label: String, onClick: () -> Unit): TextView =
        TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 10.5f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(10f), dp(4f), dp(10f), dp(4f))
            background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(Color.parseColor("#24FFFFFF"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = dp(5f) }
            setOnClickListener { onClick() }
        }

    private fun buildPill(
        items: Set<OverlayItem>,
        opacityPct: Int,
        scale: OverlayScale,
    ): LinearLayout {
        val f = scale.factor
        val bg = GradientDrawable().apply {
            cornerRadius = dp(20f * f).toFloat()
            setColor(bgColor(opacityPct, lastOverheat))
            setStroke(dp(1f), strokeColor(lastOverheat))
        }
        pillBg = bg

        val pillView = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11f * f), dp(5f * f), dp(5f * f), dp(5f * f))
            background = bg
        }

        val bolt = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_bolt)
            layoutParams = LinearLayout.LayoutParams(dp(15f * f), dp(15f * f)).apply {
                marginEnd = dp(8f * f)
            }
        }
        pillView.addView(bolt)

        itemViews.clear()
        val ordered = OverlayItem.values().filter { it in items }
        ordered.forEachIndexed { idx, item ->
            if (idx > 0) {
                val sep = View(context).apply {
                    setBackgroundColor(Color.parseColor("#2EFFFFFF"))
                    layoutParams = LinearLayout.LayoutParams(dp(1f), dp(11f * f)).apply {
                        marginEnd = dp(8f * f)
                    }
                }
                pillView.addView(sep)
            }
            val tv = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 11.5f * f
                setSingleLine(true)
                letterSpacing = 0.02f
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = dp(8f * f) }
            }
            itemViews[item] = tv
            pillView.addView(tv)
        }

        val hideSize = dp(24f * f)
        val hidePad = dp(5f * f)
        val hideButton = ImageView(context).apply {
            setImageResource(R.drawable.ic_overlay_minimize)
            setPadding(hidePad, hidePad, hidePad, hidePad)
            contentDescription = strings.overlayHide
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1FFFFFFF"))
            }
            layoutParams = LinearLayout.LayoutParams(hideSize, hideSize)
            setOnClickListener { setMode(Mode.MINI, persistCollapsed = true, collapsedVal = true) }
        }
        pillView.addView(hideButton)
        return pillView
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
        drawer = null
        drawerTimer = null
        pillBg = null
        itemViews.clear()
    }

    fun destroy() = hide()

    fun reposition() {
        root?.post { place(animated = false, byCenter = false) }
    }

    fun render(d: OverlayData) {
        lastData = d
        if (root == null) return

        drawerTimer?.text = formatElapsed(d.sessionMs)

        val overheat = d.tempWarningC > 0 && d.tempC != null && d.tempC >= d.tempWarningC
        if (overheat != lastOverheat) {
            lastOverheat = overheat
            val opacity = prefs.settings.value.overlayOpacity
            pillBg?.setColor(bgColor(opacity, overheat))
            pillBg?.setStroke(dp(if (overheat) 1.5f else 1f), strokeColor(overheat))
        }

        val tempText = d.tempC?.let { "${it.roundToInt()}°" } ?: "—"
        itemViews[OverlayItem.TEMP]?.text = labelValue(
            d.tempSource,
            tempText,
            tempColor(d.tempC, d.tempWarningC),
        )

        val fpsText = d.fps?.toString() ?: "—"
        itemViews[OverlayItem.FPS]?.text = labelValue("FPS", fpsText, fpsColor(d.fps, d.refreshHz))

        val gpuText = when {
            d.gpu != null -> "${d.gpu}%"
            d.gpuClockMhz != null -> "${d.gpuClockMhz}M"
            else -> "—"
        }
        itemViews[OverlayItem.GPU]?.text = labelValue("GPU", gpuText, gpuColor(d.gpu))

        val batColor = when {
            d.charging -> Color.parseColor("#69F0AE")
            d.battery != null && d.battery <= 20 -> Color.parseColor("#FF5252")
            else -> Color.WHITE
        }
        itemViews[OverlayItem.BATTERY]?.text = labelValue(
            if (d.charging) "BAT+" else "BAT",
            d.battery?.let { "$it%" } ?: "—",
            batColor,
        )

        itemViews[OverlayItem.RAM]?.text = labelValue(
            "RAM",
            d.ramFreeGb?.let { String.format(Locale.US, "%.1fG", it) } ?: "—",
        )

        itemViews[OverlayItem.CLOCK]?.text = d.clock
    }

    private fun formatElapsed(ms: Long): String {
        val totalSec = (ms / 1_000L).coerceAtLeast(0L)
        val h = totalSec / 3_600L
        val m = (totalSec % 3_600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun tempColor(c: Float?, warningC: Int): Int {
        if (c == null) return Color.WHITE
        val warn = if (warningC > 0) warningC.toFloat() else 45f
        return when {
            c >= warn -> Color.parseColor("#FF5252")
            c >= (warn - 4f) -> Color.parseColor("#FFB74D")
            else -> Color.parseColor("#69F0AE")
        }
    }

    private fun fpsColor(fps: Int?, refreshHz: Int): Int {
        if (fps == null) return Color.WHITE
        val highTarget = if (refreshHz >= 90) 75 else 52
        val midTarget = if (refreshHz >= 90) 45 else 35
        return when {
            fps >= highTarget -> Color.parseColor("#69F0AE")
            fps >= midTarget -> Color.parseColor("#FFB74D")
            else -> Color.parseColor("#FF5252")
        }
    }

    private fun gpuColor(gpu: Int?): Int = when {
        gpu == null -> Color.WHITE
        gpu >= 90 -> Color.parseColor("#FF5252")
        gpu >= 75 -> Color.parseColor("#FFB74D")
        else -> Color.parseColor("#4FC3F7")
    }

    private fun labelValue(label: String, value: String, valueColor: Int = Color.WHITE): CharSequence {
        val sb = SpannableStringBuilder()
        sb.append(label).append(' ')
        sb.setSpan(ForegroundColorSpan(Color.parseColor("#9DB4D0")), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(RelativeSizeSpan(0.78f), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val start = sb.length
        sb.append(value)
        sb.setSpan(ForegroundColorSpan(valueColor), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }

    private fun setMode(newMode: Mode, persistCollapsed: Boolean, collapsedVal: Boolean) {
        mode = newMode
        if (persistCollapsed) {
            prefs.update { it.copy(overlayCollapsed = collapsedVal) }
        }
        applyMode()
        root?.post { place(animated = false, byCenter = false) }
    }

    private fun applyMode() {
        pill?.visibility = if (mode == Mode.PILL) View.VISIBLE else View.GONE
        mini?.visibility = if (mode == Mode.MINI) View.VISIBLE else View.GONE
        drawer?.visibility = if (mode == Mode.DRAWER) View.VISIBLE else View.GONE
    }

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
                } else if (mode == Mode.MINI && ev.actionMasked == MotionEvent.ACTION_UP) {
                    setMode(Mode.DRAWER, persistCollapsed = false, collapsedVal = true)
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

    private fun place(animated: Boolean, byCenter: Boolean) {
        val r = root ?: return
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.displayCutout(),
        )
        val w = if (r.width > 0) r.width else r.measuredWidth
        val h = if (r.height > 0) r.height else r.measuredHeight
        val margin = dp(8f)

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
            duration = 260
            interpolator = DecelerateInterpolator(1.8f)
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
