package com.gviq.space.ui.common

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.gviq.space.data.WaveMode
import com.gviq.space.ui.theme.BlueLight
import com.gviq.space.ui.theme.BlueMid
import com.gviq.space.ui.theme.NavyDeep
import kotlin.math.PI
import kotlin.math.sin

private val TWO_PI = (2.0 * PI).toFloat()

private class Wave(
    val base: Float,     // posisi vertikal (0..1 tinggi layar)
    val amp: Float,      // tinggi gelombang
    val length: Float,   // panjang gelombang (x lebar layar)
    val cycles: Int,     // kecepatan: siklus per 24 detik
    val dir: Float,      // arah gerak: 1 atau -1
    val parallax: Float, // seberapa jauh ikut bergeser saat carousel digeser
    val alpha: Float,    // makin kecil = makin samar
    val tint: Int,       // 0 = warna game, 1 = biru tengah, 2 = biru muda
)

private val Waves = listOf(
    Wave(0.64f, 0.050f, 1.25f, 1, 1f, 1.2f, 0.20f, 0),
    Wave(0.75f, 0.045f, 0.85f, 2, -1f, -1.6f, 0.28f, 1),
    Wave(0.86f, 0.035f, 0.60f, 3, 1f, 2.0f, 0.16f, 2),
)

/** Memantau status hemat daya (Power Save Mode) secara dinamis. */
@Composable
fun rememberPowerSaveMode(): Boolean {
    val context = LocalContext.current
    val pm = remember(context) { context.getSystemService(PowerManager::class.java) }
    var powerSave by remember { mutableStateOf(pm?.isPowerSaveMode == true) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                powerSave = pm?.isPowerSaveMode == true
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return powerSave
}

/**
 * Latar gelombang teroptimasi:
 * - STEP diskalakan oleh density (ringan di layar QHD/2K).
 * - Brush dan Path di-cache untuk menghindari alokasi per frame (mengurangi GC jank).
 * - Otomatis berhenti saat mode hemat daya aktif atau mode gelombang OFF.
 */
@Composable
fun WaveBackground(
    accent: Color,
    modifier: Modifier = Modifier,
    scroll: () -> Float = { 0f },
    mode: WaveMode = WaveMode.NORMAL,
) {
    val powerSave = rememberPowerSaveMode()
    val color by animateColorAsState(accent, tween(650), label = "waveColor")
    val density = LocalDensity.current.density
    val stepPx = remember(density) { (10f * density).coerceAtLeast(16f) }

    val time: State<Float> = if (powerSave || mode == WaveMode.OFF) {
        remember { mutableStateOf(0.12f) }
    } else {
        rememberInfiniteTransition(label = "waves").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (mode == WaveMode.CALM) 40_000 else 24_000, easing = LinearEasing),
            ),
            label = "t",
        )
    }

    val fill = remember { Path() }
    val line = remember { Path() }
    val bgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFF060E1C), Color(0xFF0B1F3F), NavyDeep))
    }

    // Cache brush gradien agar tidak dibuat ulang 60-120x per detik
    var cachedW by remember { mutableStateOf(0f) }
    var cachedH by remember { mutableStateOf(0f) }
    var cachedColor by remember { mutableStateOf(Color.Unspecified) }
    var cachedGlow by remember { mutableStateOf<Brush?>(null) }
    var cachedWaveFills by remember { mutableStateOf<List<Brush>>(emptyList()) }
    var cachedWaveStrokes by remember { mutableStateOf<List<Color>>(emptyList()) }

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = time.value
        val shift = scroll()

        if (w != cachedW || h != cachedH || color != cachedColor) {
            cachedW = w
            cachedH = h
            cachedColor = color
            cachedGlow = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.42f),
                radius = w * 0.58f,
            )
            cachedWaveFills = Waves.map { wave ->
                val tint = when (wave.tint) {
                    0 -> color
                    1 -> BlueMid
                    else -> BlueLight
                }
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = wave.alpha), Color.Transparent),
                    startY = h * (wave.base - wave.amp),
                    endY = h,
                )
            }
            cachedWaveStrokes = Waves.map { wave ->
                val tint = when (wave.tint) {
                    0 -> color
                    1 -> BlueMid
                    else -> BlueLight
                }
                tint.copy(alpha = (wave.alpha * 1.8f).coerceAtMost(0.5f))
            }
        }

        drawRect(bgBrush)
        cachedGlow?.let { drawRect(it) }

        val strokeWidth = 1.4.dp.toPx()
        for (idx in Waves.indices) {
            val wave = Waves[idx]
            val base = h * wave.base
            val amp = h * wave.amp
            val k1 = TWO_PI / (w * wave.length)
            val k2 = k1 * 1.9f
            val p1 = TWO_PI * wave.cycles * t * wave.dir + shift * wave.parallax
            val p2 = -TWO_PI * (wave.cycles + 1) * t * wave.dir + shift * wave.parallax * 0.6f

            fill.reset()
            line.reset()
            var x = 0f
            while (x <= w + stepPx) {
                val y = base + amp * sin(k1 * x + p1) + amp * 0.35f * sin(k2 * x + p2)
                if (x == 0f) {
                    line.moveTo(x, y)
                    fill.moveTo(x, h)
                    fill.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    fill.lineTo(x, y)
                }
                x += stepPx
            }
            fill.lineTo(w + stepPx, h)
            fill.close()

            drawPath(fill, cachedWaveFills[idx])
            drawPath(line, cachedWaveStrokes[idx], style = Stroke(width = strokeWidth))
        }
    }
}
