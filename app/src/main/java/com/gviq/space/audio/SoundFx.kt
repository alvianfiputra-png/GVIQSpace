package com.gviq.space.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.gviq.space.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Empat efek suara stereo 48kHz terpisah di `res/raw`:
 *  - ENTER  -> sfx_enter  : selesai loading / masuk ke beranda
 *  - CLICK  -> sfx_click  : klik tombol, tab, toggle, chip, atau kartu samping
 *  - SWIPE  -> sfx_swipe  : geser carousel game
 *  - LAUNCH -> sfx_launch : tombol MULAI (memasuki game)
 */
enum class Sfx { ENTER, CLICK, SWIPE, LAUNCH }

class SoundFx(context: Context) {

    private val appContext = context.applicationContext
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    @Volatile private var pendingEffect: Sfx? = null
    @Volatile private var pendingAt = 0L

    private var lastClickAt = 0L
    private var lastSwipeAt = 0L

    /** Dimatikan dari Pengaturan › Audio. */
    @Volatile var enabled = true

    /** Volume 0.0f..1.0f dari slider Volume Efek Suara di Pengaturan. */
    @Volatile var volume = 0.85f

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) {
                loaded.add(id)
                val e = pendingEffect
                if (e != null && ids[e] == id &&
                    SystemClock.uptimeMillis() - pendingAt < PENDING_MS
                ) {
                    pendingEffect = null
                    start(e)
                }
            }
        }
        ids[Sfx.ENTER] = pool.load(appContext, R.raw.sfx_enter, 2)
        ids[Sfx.CLICK] = pool.load(appContext, R.raw.sfx_click, 1)
        ids[Sfx.SWIPE] = pool.load(appContext, R.raw.sfx_swipe, 1)
        ids[Sfx.LAUNCH] = pool.load(appContext, R.raw.sfx_launch, 3)
    }

    fun play(effect: Sfx, preview: Boolean = false) {
        if (!enabled && !preview) return
        // Ikuti mode dering HP (kecuali saat pengguna sengaja mengetuk tombol Tes SFX)
        if (!preview && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val now = SystemClock.uptimeMillis()

        if (!preview) {
            when (effect) {
                Sfx.CLICK -> {
                    if (now - lastClickAt < CLICK_GAP_MS) return
                    lastClickAt = now
                }
                Sfx.SWIPE -> {
                    if (now - lastSwipeAt < SWIPE_GAP_MS || now - lastClickAt < TAP_SUPPRESS_MS) return
                    lastSwipeAt = now
                }
                else -> Unit
            }
        }

        val id = ids[effect] ?: return
        if (id in loaded) {
            start(effect)
        } else {
            pendingEffect = effect
            pendingAt = now
        }
    }

    private fun start(effect: Sfx) {
        val id = ids[effect] ?: return
        val gain = when (effect) {
            Sfx.ENTER -> volume * 0.90f
            Sfx.CLICK -> volume * 0.78f
            Sfx.SWIPE -> volume * 0.82f
            Sfx.LAUNCH -> volume
        }.coerceIn(0f, 1f)
        val priority = when (effect) {
            Sfx.LAUNCH -> 3
            Sfx.ENTER -> 2
            else -> 1
        }
        pool.play(id, gain, gain, priority, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val CLICK_GAP_MS = 55L       // responsif untuk ketukan cepat
        const val SWIPE_GAP_MS = 85L       // geseran cepat tidak menumpuk
        const val TAP_SUPPRESS_MS = 450L   // cegah suara dobel sesudah klik kartu samping
        const val PENDING_MS = 1_800L
    }
}

val LocalSoundFx = staticCompositionLocalOf<SoundFx?> { null }

@Composable
fun rememberSoundFx(): SoundFx {
    val context = LocalContext.current
    val fx = remember { SoundFx(context) }
    DisposableEffect(fx) { onDispose { fx.release() } }
    return fx
}
