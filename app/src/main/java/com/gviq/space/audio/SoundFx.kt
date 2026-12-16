package com.gviq.space.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx { TICK, SELECT, LAUNCH }

/** Efek suara dibuat lewat kode (tanpa file audio), lalu dimuat ke SoundPool. */
class SoundFx(context: Context) {

    private val appContext = context.applicationContext
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = HashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private var lastAny = 0L
    private var lastSelect = 0L

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) loaded.add(id) }
        ids[Sfx.TICK] = load("tick", tickPcm())
        ids[Sfx.SELECT] = load("select", selectPcm())
        ids[Sfx.LAUNCH] = load("launch", launchPcm())
    }

    fun play(effect: Sfx) {
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = ids[effect] ?: return
        if (id !in loaded) return

        val now = SystemClock.uptimeMillis()
        // "tik" tidak boleh menimpa "ding" saat kartu samping di-tap, atau terlalu rapat
        if (effect == Sfx.TICK && (now - lastAny < 60 || now - lastSelect < 450)) return
        lastAny = now
        if (effect == Sfx.SELECT) lastSelect = now

        val rate = if (effect == Sfx.TICK) 0.95f + Random.nextFloat() * 0.15f else 1f
        pool.play(id, VOLUME, VOLUME, 1, 0, rate)
    }

    fun release() = pool.release()

    private fun load(name: String, pcm: ShortArray): Int {
        val file = File(appContext.cacheDir, "gviq_$name.wav")
        file.writeBytes(wav(pcm))
        return pool.load(file.absolutePath, 1)
    }

    // ---- sintesis suara ----

    private fun tone(freq: Float, t: Float): Float = sin(TWO_PI * freq * t)

    private fun synth(ms: Int, f: (t: Float, p: Float) -> Float): ShortArray {
        val n = SR * ms / 1000
        return ShortArray(n) { i ->
            val t = i / SR.toFloat()
            val p = i / n.toFloat()
            (f(t, p).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
    }

    private fun tickPcm() = synth(40) { t, _ ->
        val env = minOf(1f, t / 0.002f) * exp(-t * 110f)
        (tone(2100f, t) * 0.7f + tone(4200f, t) * 0.2f) * env * 0.6f
    }

    private fun selectPcm() = synth(170) { t, _ ->
        val first = t < 0.065f
        val tt = if (first) t else t - 0.065f
        val f = if (first) 880f else 1318f
        val env = minOf(1f, tt / 0.003f) * exp(-tt * 28f)
        (tone(f, tt) * 0.8f + tone(f * 2f, tt) * 0.15f) * env * 0.7f
    }

    private fun launchPcm() = synth(340) { t, p ->
        val f0 = 420f
        val f1 = 1700f
        val dur = 0.34f
        val k = f1 / f0
        val phase = TWO_PI * f0 * dur / ln(k) * (k.pow(t / dur) - 1f)
        val env = minOf(1f, t / 0.012f) * (1f - p).pow(1.6f)
        (sin(phase) * 0.7f + sin(phase * 2f) * 0.2f) * env * 0.75f
    }

    private fun wav(pcm: ShortArray): ByteArray {
        val dataLen = pcm.size * 2
        val b = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray())
        b.putInt(36 + dataLen)
        b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray())
        b.putInt(16)
        b.putShort(1.toShort())      // PCM
        b.putShort(1.toShort())      // mono
        b.putInt(SR)
        b.putInt(SR * 2)
        b.putShort(2.toShort())
        b.putShort(16.toShort())
        b.put("data".toByteArray())
        b.putInt(dataLen)
        pcm.forEach { b.putShort(it) }
        return b.array()
    }

    private companion object {
        const val SR = 22_050
        const val VOLUME = 0.7f
        val TWO_PI = (2.0 * PI).toFloat()
    }
}

@Composable
fun rememberSoundFx(): SoundFx {
    val context = LocalContext.current
    val fx = remember { SoundFx(context) }
    DisposableEffect(fx) { onDispose { fx.release() } }
    return fx
}
