package com.gviq.space.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.view.Display
import java.io.File
import kotlin.math.roundToInt

data class SystemStats(
    val gpuPercent: Int? = null,      // null = sensor tidak tersedia / diblokir OS
    val gpuClockMhz: Int? = null,     // frekuensi GPU aktual (MHz) jika terbaca
    val cpuPercent: Int? = null,      // null = /proc/stat diblokir SELinux di Android 8+
    val tempC: Float? = null,
    val tempSource: String = "BAT",   // GPU / CPU / SOC / BAT
    val batteryTempC: Float? = null,
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
    val ramFreeGb: Float? = null,
    val ramTotalGb: Float? = null,
    val ramUsedPercent: Int? = null,
    val displayRefreshHz: Int = 60,
)

/**
 * Membaca metrik perangkat secara akurat (tanpa izin khusus, tanpa nilai palsu).
 * - GPU %: mendukung Qualcomm Adreno (kgsl, gpubusy delta 64-bit), MediaTek GED, ARM Mali,
 *   Samsung Exynos, Google Tensor, dan devfreq generik.
 * - GPU MHz: dibaca terpisah dari clock node agar tetap informatif bila utilisasi diblokir.
 * - Suhu: memilih nilai puncak dari zona thermal valid (GPU > CPU > SOC), fallback ke suhu baterai.
 * - CPU %: delta /proc/stat bila diizinkan kernel (tidak dipalsukan dari clock).
 * - RAM & Baterai & Refresh rate layar: selalu akurat lewat API resmi Android.
 */
class SystemMonitor(private val context: Context) {

    private var gpuPath: String? = null
    private var gpuSearched = false
    private var gpuFails = 0
    private var prevGpuBusy = -1L
    private var prevGpuTotal = -1L

    private var gpuClockPath: String? = null
    private var gpuClockSearched = false

    private var thermalPaths: List<String> = emptyList()
    private var thermalLabel = "BAT"
    private var thermalSearched = false

    private var cpuStatAllowed = true
    private var prevCpuTotal = -1L
    private var prevCpuIdle = -1L

    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    fun read(): SystemStats {
        val battery = readBattery()
        val thermal = readThermal()
        val tempC = thermal?.first ?: battery.tempC
        val tempSource = thermal?.second ?: "BAT"
        val ram = readRam()

        return SystemStats(
            gpuPercent = readGpu(),
            gpuClockMhz = readGpuClockMhz(),
            cpuPercent = readCpu(),
            tempC = tempC,
            tempSource = tempSource,
            batteryTempC = battery.tempC,
            batteryPercent = battery.percent,
            charging = battery.charging,
            ramFreeGb = ram.freeGb,
            ramTotalGb = ram.totalGb,
            ramUsedPercent = ram.usedPercent,
            displayRefreshHz = readDisplayHz(),
        )
    }

    // ---- GPU Utilization ----

    private fun readGpu(): Int? {
        if (!gpuSearched || (gpuPath == null && gpuFails >= 8)) {
            gpuSearched = true
            gpuFails = 0
            gpuPath = discoverGpuPaths().firstOrNull { parseGpu(it, trackDelta = false) != null }
            prevGpuBusy = -1L
            prevGpuTotal = -1L
        }
        val path = gpuPath ?: run {
            gpuFails++
            return null
        }
        val value = parseGpu(path, trackDelta = true)
        if (value == null) {
            gpuFails++
            if (gpuFails >= 5) {
                gpuPath = null
                gpuSearched = false
            }
        } else {
            gpuFails = 0
        }
        return value
    }

    private fun discoverGpuPaths(): List<String> {
        val paths = LinkedHashSet<String>()
        paths.addAll(GPU_PATHS)

        // Tambahkan kandidat dinamis dari devfreq & platform GPU (bervariasi per SoC/OEM)
        runCatching {
            File("/sys/class/devfreq").listFiles()?.forEach { dir ->
                val n = dir.name.lowercase()
                if ("gpu" in n || "kgsl" in n || "mali" in n || "sgx" in n || "adreno" in n || "gpufreq" in n) {
                    paths.add(File(dir, "load").path)
                    paths.add(File(dir, "gpu_load").path)
                    paths.add(File(dir, "utilization").path)
                }
            }
        }
        runCatching {
            File("/sys/devices/platform").listFiles()?.forEach { dir ->
                val n = dir.name.lowercase()
                if ("mali" in n || "kgsl" in n || "gpu" in n || "pvrsrvkm" in n) {
                    paths.add(File(dir, "utilization").path)
                    paths.add(File(dir, "gpu_utilization").path)
                    paths.add(File(dir, "gpu_busy").path)
                }
            }
        }
        return paths.toList()
    }

    private fun parseGpu(path: String, trackDelta: Boolean): Int? = runCatching {
        val f = File(path)
        if (!f.exists() || !f.canRead()) return@runCatching null
        val text = f.readText().trim()
        if (text.isEmpty()) return@runCatching null

        val nums = NUMBER.findAll(text).mapNotNull { it.value.toLongOrNull() }.toList()
        if (nums.isEmpty()) return@runCatching null

        val value: Int? = when {
            // Format Qualcomm Adreno gpubusy: "<busy> <total>" (bisa 64-bit kumulatif atau reset per baca)
            path.endsWith("gpubusy") && nums.size >= 2 -> {
                val busy = nums[0]
                val total = nums[1]
                if (total <= 0L) {
                    null
                } else if (trackDelta && prevGpuBusy >= 0L && prevGpuTotal >= 0L &&
                    busy >= prevGpuBusy && total > prevGpuTotal
                ) {
                    val dBusy = busy - prevGpuBusy
                    val dTotal = total - prevGpuTotal
                    prevGpuBusy = busy
                    prevGpuTotal = total
                    ((dBusy * 100.0) / dTotal).roundToInt()
                } else {
                    if (trackDelta) {
                        prevGpuBusy = busy
                        prevGpuTotal = total
                    }
                    ((busy * 100.0) / total).roundToInt()
                }
            }
            // Format MediaTek / Mali / devfreq: angka pertama (0..100), mis. "37 0 63" atau "42 %"
            else -> nums[0].toInt()
        }
        value?.takeIf { it in 0..100 }
    }.getOrNull()

    // ---- GPU Clock Frequency (MHz) ----

    private fun readGpuClockMhz(): Int? {
        if (!gpuClockSearched) {
            gpuClockSearched = true
            gpuClockPath = discoverGpuClockPaths().firstOrNull { parseClockMhz(it) != null }
        }
        val path = gpuClockPath ?: return null
        return parseClockMhz(path)
    }

    private fun discoverGpuClockPaths(): List<String> {
        val paths = LinkedHashSet<String>()
        paths.addAll(GPU_CLOCK_PATHS)
        runCatching {
            File("/sys/class/devfreq").listFiles()?.forEach { dir ->
                val n = dir.name.lowercase()
                if ("gpu" in n || "kgsl" in n || "mali" in n || "adreno" in n || "gpufreq" in n) {
                    paths.add(File(dir, "cur_freq").path)
                }
            }
        }
        return paths.toList()
    }

    private fun parseClockMhz(path: String): Int? = runCatching {
        val f = File(path)
        if (!f.exists() || !f.canRead()) return@runCatching null
        val raw = NUMBER.find(f.readText().trim())?.value?.toLongOrNull() ?: return@runCatching null
        if (raw <= 0L) return@runCatching null
        val mhz = when {
            raw >= 10_000_000L -> (raw / 1_000_000L).toInt() // Hz -> MHz (mis. 540000000)
            raw >= 10_000L -> (raw / 1_000L).toInt()         // kHz -> MHz (mis. 540000)
            else -> raw.toInt()                               // sudah MHz (mis. 540)
        }
        mhz.takeIf { it in 50..3500 }
    }.getOrNull()

    // ---- CPU Utilization (/proc/stat delta jika diizinkan OS) ----

    private fun readCpu(): Int? {
        if (!cpuStatAllowed) return null
        return try {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            if (!line.startsWith("cpu ")) return null
            val parts = line.trim().split(WHITESPACE).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null

            val user = parts[0]
            val nice = parts[1]
            val system = parts[2]
            val idle = parts[3]
            val iowait = parts.getOrElse(4) { 0L }
            val irq = parts.getOrElse(5) { 0L }
            val softirq = parts.getOrElse(6) { 0L }
            val steal = parts.getOrElse(7) { 0L }

            val idleAll = idle + iowait
            val total = user + nice + system + idleAll + irq + softirq + steal

            val pct = if (prevCpuTotal >= 0L && total > prevCpuTotal && idleAll >= prevCpuIdle) {
                val totalDelta = total - prevCpuTotal
                val idleDelta = idleAll - prevCpuIdle
                (((totalDelta - idleDelta) * 100.0) / totalDelta).roundToInt().coerceIn(0, 100)
            } else {
                null
            }
            prevCpuTotal = total
            prevCpuIdle = idleAll
            pct
        } catch (e: Exception) {
            cpuStatAllowed = false
            null
        }
    }

    // ---- Suhu (GPU > CPU > SOC > BAT) ----

    private fun readThermal(): Pair<Float, String>? {
        if (!thermalSearched) {
            thermalSearched = true
            val zones = File("/sys/class/thermal")
                .listFiles { f -> f.name.startsWith("thermal_zone") }
                ?: emptyArray()

            data class Candidate(val path: String, val label: String, val priority: Int)

            val candidates = zones.mapNotNull { z ->
                val type = runCatching { File(z, "type").readText().trim().lowercase() }
                    .getOrNull() ?: return@mapNotNull null
                val tempPath = File(z, "temp").path
                val (label, priority) = when {
                    "gpuss" in type || "gpu-usr" in type || type == "gpu" || "gpu" in type -> "GPU" to 0
                    "cpuss" in type || "cpu-usr" in type || "mtktscpu" in type ||
                        "cpu" in type || "big" in type || "ap_ntc" in type -> "CPU" to 1
                    "soc" in type || "tsens" in type -> "SOC" to 2
                    else -> return@mapNotNull null
                }
                Candidate(tempPath, label, priority)
            }

            // Ambil semua zona valid dengan prioritas tertinggi agar suhu puncak akurat
            val grouped = candidates
                .filter { parseTemp(it.path) != null }
                .groupBy { it.priority }

            val bestPriority = grouped.keys.minOrNull()
            val best = if (bestPriority != null) grouped[bestPriority].orEmpty() else emptyList()
            thermalPaths = best.map { it.path }
            thermalLabel = best.firstOrNull()?.label ?: "BAT"
        }

        if (thermalPaths.isEmpty()) return null
        val maxTemp = thermalPaths.mapNotNull { parseTemp(it) }.maxOrNull() ?: return null
        return maxTemp to thermalLabel
    }

    private fun parseTemp(path: String): Float? = runCatching {
        val f = File(path)
        if (!f.exists() || !f.canRead()) return@runCatching null
        val raw = f.readText().trim().toFloatOrNull() ?: return@runCatching null
        val c = when {
            raw >= 1000f -> raw / 1000f       // miliderajat (mis. 42500 -> 42.5°C)
            raw in 150f..999f -> raw / 10f    // sepersepuluh derajat (mis. 425 -> 42.5°C)
            else -> raw                        // derajat penuh
        }
        c.takeIf { it in 5f..120f }
    }.getOrNull()

    // ---- Baterai ----

    private data class BatteryInfo(val tempC: Float?, val percent: Int?, val charging: Boolean)

    private fun readBattery(): BatteryInfo {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: return BatteryInfo(null, null, false)

        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = if (rawTemp == Int.MIN_VALUE || rawTemp <= 0) null else rawTemp / 10f

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt().coerceIn(0, 100) else null

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return BatteryInfo(tempC, percent, charging)
    }

    // ---- RAM ----

    private data class RamInfo(val freeGb: Float?, val totalGb: Float?, val usedPercent: Int?)

    private fun readRam(): RamInfo {
        val am = activityManager ?: return RamInfo(null, null, null)
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val freeGb = mem.availMem / BYTES_PER_GIB
        val totalGb = if (mem.totalMem > 0L) mem.totalMem / BYTES_PER_GIB else null
        val usedPct = if (mem.totalMem > 0L) {
            (((mem.totalMem - mem.availMem) * 100.0) / mem.totalMem).roundToInt().coerceIn(0, 100)
        } else {
            null
        }
        return RamInfo(freeGb, totalGb, usedPct)
    }

    // ---- Display Refresh Rate ----

    private fun readDisplayHz(): Int {
        val rate = runCatching {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
        }.getOrNull() ?: 60f
        return rate.roundToInt().coerceIn(30, 360)
    }

    private companion object {
        const val BYTES_PER_GIB = 1_073_741_824f
        val NUMBER = Regex("\\d+")
        val WHITESPACE = Regex("\\s+")

        // Lokasi sensor GPU umum (Qualcomm, MediaTek, Mali, Exynos, PowerVR)
        val GPU_PATHS = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/kgsl/kgsl-3d0/gpubusy",
            "/sys/class/kgsl/kgsl-3d0/devfreq/gpu_load",
            "/sys/kernel/ged/hal/gpu_utilization",
            "/sys/module/ged/parameters/gpu_loading",
            "/sys/kernel/gpu/gpu_busy",
            "/proc/mali/utilization",
            "/sys/devices/platform/mali/utilization",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/class/misc/mali0/device/gpu_utilization",
            "/sys/devices/platform/pvrsrvkm/utilization",
            "/sys/class/devfreq/gpufreq/load",
        )

        val GPU_CLOCK_PATHS = listOf(
            "/sys/class/kgsl/kgsl-3d0/clock_mhz",
            "/sys/class/kgsl/kgsl-3d0/gpuclk",
            "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq",
            "/sys/kernel/gpu/gpu_clock",
        )
    }
}
