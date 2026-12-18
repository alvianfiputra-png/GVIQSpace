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
import com.gviq.space.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Suara (file di res/raw, sudah dipotong dan diseimbangkan volumenya):
 *  SELECT / SWIPE -> sfx_select : memilih game (tap kartu samping / geser)
 *  ENTER          -> sfx_enter  : masuk halaman pilih game, setelah animasi loading
 *  LAUNCH         -> sfx_launch : tombol MULAI
 */
enum class Sfx { SELECT, SWIPE, ENTER, LAUNCH }

class SoundFx(context: Context) {

    private val appContext = context.applicationContext
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()

    // Jika suara diminta sebelum selesai dimuat, mainkan begitu siap (maksimal PENDING_MS)
    @Volatile private var pendingEffect: Sfx? = null
    @Volatile private var pendingAt = 0L

    private var lastSelectAt = 0L
    private var lastSwipeAt = 0L

    /** Dimatikan dari Pengaturan › Efek suara. */
    @Volatile var enabled = true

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
        val select = pool.load(appContext, R.raw.sfx_select, 1)
        ids[Sfx.SELECT] = select
        ids[Sfx.SWIPE] = select
        ids[Sfx.ENTER] = pool.load(appContext, R.raw.sfx_enter, 1)
        ids[Sfx.LAUNCH] = pool.load(appContext, R.raw.sfx_launch, 1)
    }

    fun play(effect: Sfx) {
        if (!enabled) return
        // Mengikuti mode dering: HP silent/getar = tidak berbunyi
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val now = SystemClock.uptimeMillis()

        when (effect) {
            Sfx.SELECT -> {
                if (now - lastSelectAt < SELECT_GAP_MS) return
                lastSelectAt = now
            }
            Sfx.SWIPE -> {
                // Geseran cepat jangan menumpuk, dan jangan bunyi dobel setelah tap kartu
                if (now - lastSwipeAt < SWIPE_GAP_MS || now - lastSelectAt < TAP_SUPPRESS_MS) return
                lastSwipeAt = now
            }
            else -> Unit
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
        pool.play(id, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val VOLUME = 0.9f            // 0.0 - 1.0, turunkan jika terlalu keras
        const val SELECT_GAP_MS = 120L     // jeda minimal antar tap kartu
        const val SWIPE_GAP_MS = 80L       // jeda minimal antar suara geser
        const val TAP_SUPPRESS_MS = 700L   // setelah tap, suara geser otomatis ditahan
        const val PENDING_MS = 1_500L
    }
}

@Composable
fun rememberSoundFx(): SoundFx {
    val context = LocalContext.current
    val fx = remember { SoundFx(context) }
    DisposableEffect(fx) { onDispose { fx.release() } }
    return fx
}
