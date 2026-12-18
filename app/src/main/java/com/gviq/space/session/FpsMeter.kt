package com.gviq.space.session

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit

/**
 * FPS game lain, best-effort. Android tidak menyediakan API resmi untuk ini.
 * Memakai `dumpsys SurfaceFlinger --latency`, yang hanya bisa jalan jika izin DUMP
 * diberikan lewat ADB (sekali saja). Tanpa itu atau jika gagal, hasilnya null ("—").
 */
class FpsMeter(private val context: Context) {

    private var layer: String? = null
    private var fails = 0
    private var retryAt = 0L

    fun read(pkg: String): Int? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.DUMP) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val now = SystemClock.elapsedRealtime()
        if (now < retryAt) return null

        val result: Int? = try {
            val name = layer ?: findLayer(pkg)
            if (name == null) {
                null
            } else {
                layer = name
                val out = exec("dumpsys", "SurfaceFlinger", "--latency", name)
                parse(out)
            }
        } catch (e: Exception) {
            null
        }

        if (result == null) {
            layer = null
            fails++
            if (fails >= 5) {          // jangan terus-menerus memanggil dumpsys jika gagal
                retryAt = now + 30_000L
                fails = 0
            }
        } else {
            fails = 0
        }
        return result
    }

    private fun findLayer(pkg: String): String? {
        val lines = exec("dumpsys", "SurfaceFlinger", "--list")
            .lines()
            .map { it.trim() }
            .filter { pkg in it }
        return lines.lastOrNull { "SurfaceView" in it }
            ?: lines.lastOrNull { !it.startsWith("Background for") && !it.startsWith("Bounds for") }
    }

    /** Baris pertama = periode refresh; berikutnya tiga kolom waktu (ns). Kolom ke-2 = waktu tampil. */
    private fun parse(out: String): Int? {
        val times = out.lines().drop(1).mapNotNull { line ->
            val p = line.trim().split(Regex("\\s+"))
            if (p.size < 3) null else p[1].toLongOrNull()
        }.filter { it > 0L && it != Long.MAX_VALUE }
        if (times.size < 2) return null
        val last = times.max()
        val count = times.count { it > last - 1_000_000_000L }
        return count.coerceAtMost(240)
    }

    private fun exec(vararg cmd: String): String {
        val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val text = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor(1, TimeUnit.SECONDS)
        process.destroy()
        return text
    }
}
