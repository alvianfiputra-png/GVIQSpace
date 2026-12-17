package com.gviq.space.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File

data class SystemStats(
    val gpuPercent: Int? = null,     // null = tidak bisa dibaca di HP ini
    val tempC: Float? = null,
    val tempSource: String = "BAT",  // BAT (baterai) / CPU / GPU
)

/**
 * Membaca beban GPU dan suhu tanpa izin khusus (best-effort).
 * Android membatasi aplikasi biasa: banyak HP memblokir file sensor GPU,
 * sehingga GPU bisa saja tidak terbaca (null). Suhu otomatis jatuh ke
 * suhu baterai, yang selalu tersedia.
 */
class SystemMonitor(private val context: Context) {

    private var gpuPath: String? = null
    private var gpuSearched = false

    private var thermalPath: String? = null
    private var thermalLabel = "BAT"
    private var thermalSearched = false

    fun read(): SystemStats {
        val temp: Pair<Float, String>? = readThermal() ?: readBattery()?.let { it to "BAT" }
        return SystemStats(
            gpuPercent = readGpu(),
            tempC = temp?.first,
            tempSource = temp?.second ?: "BAT",
        )
    }

    // ---- GPU ----

    private fun readGpu(): Int? {
        if (!gpuSearched) {
            gpuSearched = true
            gpuPath = GPU_PATHS.firstOrNull { parseGpu(it) != null }
        }
        val path = gpuPath ?: return null
        return parseGpu(path)
    }

    private fun parseGpu(path: String): Int? = runCatching {
        val nums = NUMBER.findAll(File(path).readText()).map { it.value.toInt() }.toList()
        val value: Int? = when {
            nums.isEmpty() -> null
            // format "busy total" (Qualcomm gpubusy)
            path.endsWith("gpubusy") && nums.size >= 2 && nums[1] > 0 -> nums[0] * 100 / nums[1]
            else -> nums[0]
        }
        value?.takeIf { it in 0..100 }
    }.getOrNull()

    // ---- Suhu ----

    private fun readThermal(): Pair<Float, String>? {
        if (!thermalSearched) {
            thermalSearched = true
            val zones = File("/sys/class/thermal")
                .listFiles { f -> f.name.startsWith("thermal_zone") }
                ?: emptyArray()

            val candidates = zones.mapNotNull { z ->
                val type = runCatching { File(z, "type").readText().trim().lowercase() }
                    .getOrNull() ?: return@mapNotNull null
                val label = when {
                    "gpu" in type -> "GPU"
                    "cpu" in type || "soc" in type -> "CPU"
                    else -> return@mapNotNull null
                }
                Triple(File(z, "temp").path, label, if (label == "GPU") 0 else 1)
            }.sortedBy { it.third }

            val ok = candidates.firstOrNull { parseTemp(it.first) != null }
            thermalPath = ok?.first
            thermalLabel = ok?.second ?: "BAT"
        }
        val path = thermalPath ?: return null
        val c = parseTemp(path) ?: return null
        return c to thermalLabel
    }

    private fun parseTemp(path: String): Float? = runCatching {
        val raw = File(path).readText().trim().toFloat()
        val c = if (raw > 1000f) raw / 1000f else raw
        c.takeIf { it in 5f..120f }
    }.getOrNull()

    private fun readBattery(): Float? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val t = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        return if (t == Int.MIN_VALUE) null else t / 10f
    }

    private companion object {
        val NUMBER = Regex("\\d+")

        // Daftar lokasi umum (Qualcomm, MediaTek, Mali). Banyak yang diblokir Android.
        val GPU_PATHS = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/gpubusy",
            "/sys/kernel/ged/hal/gpu_utilization",
            "/proc/mali/utilization",
            "/sys/devices/platform/mali/utilization",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/kernel/gpu/gpu_busy",
        )
    }
}
