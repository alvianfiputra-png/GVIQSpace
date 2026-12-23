package com.gviq.space.session

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pengukur FPS game akurat berbasis delta frame timestamp.
 *
 * 1. Utama: `dumpsys SurfaceFlinger --latency <layer>` dengan pemilihan layer cerdas
 *    (mengutamakan `SurfaceView` `(BLAST)` aktif, menyaring layer Background/Bounds/Splash)
 *    serta delta tracking agar akurat di 30/60/90/120/144/165+ FPS tanpa mentok buffer 127 frame
 *    dan tidak menampilkan FPS basi saat game pause/diam.
 * 2. Fallback: `dumpsys gfxinfo <pkg> framestats` untuk game/aplikasi berbasis HWUI.
 *
 * Catatan: Android mewajibkan izin `DUMP` (sekali lewat ADB) untuk membaca keduanya.
 */
class FpsMeter(private val context: Context) {

    private var activeLayer: String? = null
    private var activePkg: String? = null
    private var lastFrameNs: Long = 0L
    private var lastPollSource: Source = Source.NONE
    private var stalePolls = 0
    private var fails = 0
    private var retryAtMs = 0L

    private enum class Source { NONE, SURFACE_FLINGER, GFX_INFO }

    fun reset() {
        activeLayer = null
        activePkg = null
        lastFrameNs = 0L
        lastPollSource = Source.NONE
        stalePolls = 0
        fails = 0
        retryAtMs = 0L
    }

    fun read(pkg: String): Int? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.DUMP) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        if (activePkg != pkg) {
            reset()
            activePkg = pkg
        }
        val nowMs = System.currentTimeMillis()
        if (nowMs < retryAtMs) return null

        val maxHz = maxOf(240, displayRefreshHz() + 10)

        // 1) Coba SurfaceFlinger pada layer aktif yang sudah diketahui
        var fps: Int? = null
        val cached = activeLayer
        if (cached != null) {
            val out = exec("dumpsys", "SurfaceFlinger", "--latency", cached)
            val sf = parseSurfaceFlinger(out)
            if (sf != null) {
                fps = computeFps(sf.timestamps, Source.SURFACE_FLINGER, maxHz, sf.refreshHz)
                // Jika frame berhenti berubah selama >= 2 siklus, cari ulang layer (mis. pindah Scene/Surface)
                if (stalePolls >= 2) {
                    val refreshed = findBestLayer(pkg, maxHz)
                    if (refreshed != null && refreshed.name != cached) {
                        activeLayer = refreshed.name
                        lastFrameNs = 0L
                        stalePolls = 0
                        fps = computeFps(refreshed.timestamps, Source.SURFACE_FLINGER, maxHz, refreshed.refreshHz)
                    }
                }
            } else {
                activeLayer = null
                lastFrameNs = 0L
            }
        }

        // 2) Belum punya layer aktif -> pindai & probe kandidat terbaik
        if (fps == null && activeLayer == null) {
            val best = findBestLayer(pkg, maxHz)
            if (best != null) {
                activeLayer = best.name
                lastFrameNs = 0L
                stalePolls = 0
                fps = computeFps(best.timestamps, Source.SURFACE_FLINGER, maxHz, best.refreshHz)
            }
        }

        // 3) Fallback ke gfxinfo framestats bila SurfaceFlinger tidak menghasilkan frame valid
        if (fps == null) {
            val gfxTimes = readGfxInfoTimestamps(pkg)
            if (gfxTimes.size >= 2) {
                fps = computeFps(gfxTimes, Source.GFX_INFO, maxHz, null)
            }
        }

        if (fps == null) {
            fails++
            if (fails >= 5) {
                // Jeda singkat saja (8 detik) agar cepat pulih saat game selesai memuat
                retryAtMs = nowMs + 8_000L
                fails = 0
            }
        } else {
            fails = 0
        }
        return fps
    }

    // ---- Delta FPS computation ----

    private fun computeFps(
        timestamps: List<Long>,
        source: Source,
        maxHz: Int,
        sfRefreshHz: Int?,
    ): Int? {
        if (timestamps.size < 2) return null
        val newest = timestamps.last()
        val cap = maxOf(maxHz, sfRefreshHz?.plus(10) ?: 0)

        // Deteksi frame basi jika epoch jam cocok dengan System.nanoTime() (CLOCK_MONOTONIC)
        val nowNs = System.nanoTime()
        val sameClockEpoch = abs(nowNs - newest) < 60_000_000_000L
        if (sameClockEpoch && nowNs - newest > STALE_LIMIT_NS) {
            lastFrameNs = newest
            lastPollSource = source
            stalePolls++
            return 0
        }

        // Reset baseline bila sumber data berubah atau timestamp mundur (recreate surface)
        if (source != lastPollSource || newest < lastFrameNs) {
            lastFrameNs = 0L
            lastPollSource = source
        }

        val rawFps: Double? = if (lastFrameNs > 0L) {
            when {
                newest == lastFrameNs -> {
                    // Tidak ada frame baru sejak poll terakhir
                    stalePolls++
                    return if (stalePolls >= 2) 0 else null
                }
                lastFrameNs >= timestamps.first() -> {
                    // Jalur paling akurat: hitung jumlah frame baru tepat setelah baseline terakhir
                    stalePolls = 0
                    val newCount = timestamps.count { it > lastFrameNs }
                    val elapsedNs = newest - lastFrameNs
                    if (newCount > 0 && elapsedNs in MIN_WINDOW_NS..MAX_WINDOW_NS) {
                        newCount * 1_000_000_000.0 / elapsedNs
                    } else {
                        spanFps(timestamps)
                    }
                }
                else -> {
                    // Ring buffer terlewati penuh (>127 frame dalam 1 siklus, mis. 144/165 FPS):
                    // gunakan rentang penuh isi buffer yang berurutan agar tetap akurat.
                    stalePolls = 0
                    spanFps(timestamps)
                }
            }
        } else {
            stalePolls = 0
            spanFps(timestamps)
        }

        lastFrameNs = newest
        return rawFps?.roundToInt()?.coerceIn(0, cap)
    }

    /** Menghitung FPS rata-rata dari rentang 1 detik terakhir dalam array timestamp terurut. */
    private fun spanFps(sortedTs: List<Long>): Double? {
        if (sortedTs.size < 2) return null
        val newest = sortedTs.last()
        val window = sortedTs.filter { it >= newest - 1_000_000_000L }
        val sample = if (window.size >= 2) window else sortedTs
        val span = sample.last() - sample.first()
        if (span < MIN_WINDOW_NS) return null
        return (sample.size - 1) * 1_000_000_000.0 / span
    }

    // ---- SurfaceFlinger layer scoring & probing ----

    private data class LayerProbe(val name: String, val timestamps: List<Long>, val refreshHz: Int?)
    private data class SfData(val timestamps: List<Long>, val refreshHz: Int?)

    private fun findBestLayer(pkg: String, maxHz: Int): LayerProbe? {
        val listOut = exec("dumpsys", "SurfaceFlinger", "--list")
        if (listOut.isEmpty()) return null

        val candidates = listOut.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && pkg in it && !isIgnoredLayer(it) }
            .sortedWith(compareBy({ layerPriority(it, pkg) }, { -extractLayerId(it) }))
            .take(6)
            .toList()

        if (candidates.isEmpty()) return null

        val nowNs = System.nanoTime()
        var best: LayerProbe? = null
        var bestScore = Long.MIN_VALUE

        for (name in candidates) {
            val sf = parseSurfaceFlinger(exec("dumpsys", "SurfaceFlinger", "--latency", name)) ?: continue
            val newest = sf.timestamps.last()
            val ageBonus = if (abs(nowNs - newest) < 60_000_000_000L && nowNs - newest < 3_000_000_000L) {
                1_000_000_000_000L
            } else {
                0L
            }
            val priorityBonus = (5 - layerPriority(name, pkg)) * 100_000_000_000L
            val score = ageBonus + priorityBonus + sf.timestamps.size
            if (score > bestScore) {
                bestScore = score
                best = LayerProbe(name, sf.timestamps, sf.refreshHz)
            }
            // Jika sudah ketemu SurfaceView BLAST aktif yang segar, langsung pakai supaya cepat
            if (layerPriority(name, pkg) == 0 && ageBonus > 0L && sf.timestamps.size >= 4) {
                break
            }
        }
        return best
    }

    private fun isIgnoredLayer(name: String): Boolean {
        val l = name.lowercase()
        return l.startsWith("background for") ||
            l.startsWith("bounds for") ||
            l.startsWith("splash screen") ||
            l.startsWith("snapshotstartingwindow") ||
            l.startsWith("dim layer") ||
            l.startsWith("bbqwrapper") ||
            l.startsWith("letterbox") ||
            l.startsWith("input consumer") ||
            l.startsWith("wallpaper")
    }

    private fun layerPriority(name: String, pkg: String): Int = when {
        "SurfaceView" in name && "(BLAST)" in name -> 0
        "SurfaceView" in name -> 1
        "TextureView" in name || "(BLAST)" in name -> 2
        "$pkg/" in name -> 3
        else -> 4
    }

    private fun extractLayerId(name: String): Int =
        LAYER_ID_REGEX.find(name)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

    /**
     * Format output `dumpsys SurfaceFlinger --latency <layer>`:
     * Baris 0: periode refresh dalam nanodetik.
     * Baris 1..N: desiredPresentTime  actualPresentTime  frameReadyTime (ns, CLOCK_MONOTONIC).
     */
    private fun parseSurfaceFlinger(out: String): SfData? {
        if (out.isEmpty()) return null
        val lines = out.lines()
        if (lines.size < 3) return null

        val refreshNs = lines.first().trim().toLongOrNull()
        val refreshHz = if (refreshNs != null && refreshNs in 2_000_000L..50_000_000L) {
            (1_000_000_000.0 / refreshNs).roundToInt()
        } else {
            null
        }

        val times = lines.drop(1).mapNotNull { line ->
            val p = line.trim().split(WHITESPACE)
            if (p.size < 3) null else p[1].toLongOrNull()
        }
            .filter { it > 0L && it != Long.MAX_VALUE }
            .distinct()
            .sorted()

        return if (times.size >= 2) SfData(times, refreshHz) else null
    }

    // ---- Fallback: dumpsys gfxinfo <pkg> framestats ----

    private fun readGfxInfoTimestamps(pkg: String): List<Long> {
        val out = exec("dumpsys", "gfxinfo", pkg, "framestats")
        if (out.isEmpty()) return emptyList()

        var inData = false
        val times = ArrayList<Long>(128)
        for (line in out.lineSequence()) {
            val t = line.trim()
            if (t == "---PROFILEDATA---") {
                inData = !inData
                continue
            }
            if (!inData || t.startsWith("Flags,")) continue
            val cols = t.split(',')
            if (cols.size <= 13) continue
            // Kolom 13 = FrameCompleted (ns, CLOCK_MONOTONIC); fallback ke IntendedVsync (kolom 1)
            val completed = cols[13].toLongOrNull()?.takeIf { it > 0L && it != Long.MAX_VALUE }
                ?: cols[1].toLongOrNull()?.takeIf { it > 0L && it != Long.MAX_VALUE }
                ?: continue
            times.add(completed)
        }
        return times.distinct().sorted()
    }

    // ---- Util ----

    private fun displayRefreshHz(): Int {
        val rate = runCatching {
            context.getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
        }.getOrNull() ?: 60f
        return rate.roundToInt().coerceIn(30, 360)
    }

    private fun exec(vararg cmd: String): String {
        var process: Process? = null
        return try {
            process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
            val text = process.inputStream.bufferedReader().use { it.readText() }
            if (!process.waitFor(1200, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly()
            }
            text
        } catch (e: Exception) {
            ""
        } finally {
            runCatching { process?.destroy() }
        }
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
        val LAYER_ID_REGEX = Regex("#(\\d+)$")
        const val MIN_WINDOW_NS = 100_000_000L       // 0.1 detik
        const val MAX_WINDOW_NS = 5_000_000_000L     // 5.0 detik
        const val STALE_LIMIT_NS = 2_000_000_000L    // > 2 detik tanpa frame baru = 0 FPS
    }
}
