package com.gviq.space.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Daftar genre best-effort. Pastikan package name cocok dengan versi game
 * yang terpasang (cek lewat URL Play Store: ...details?id=<package>).
 */
object KnownGames {
    val genres: Map<String, String> = mapOf(
        "com.mobile.legends" to "MOBA",
        "com.levelinfinite.sgameGlobal" to "MOBA",
        "com.tencent.ig" to "Battle Royale",
        "com.pubg.imobile" to "Battle Royale",
        "com.dts.freefireth" to "Battle Royale",
        "com.dts.freefiremax" to "Battle Royale",
        "com.garena.game.codm" to "Battle Royale",
        "com.activision.callofduty.shooter" to "Battle Royale",
        "com.miHoYo.GenshinImpact" to "RPG",
        "com.HoYoverse.hkrpgoversea" to "RPG",
        "com.kurogame.wutheringwaves.global" to "RPG",
        "com.supercell.clashofclans" to "Strategi",
        "com.supercell.clashroyale" to "Strategi",
        "com.gameloft.android.ANMP.GloftA9HM" to "Balap",
        "com.mojang.minecraftpe" to "Sandbox",
        "com.roblox.client" to "Sandbox",
    )
}

/** Satu aplikasi yang punya ikon peluncur (ringan, tanpa bitmap). */
data class AppItem(
    val packageName: String,
    val label: String,
    val autoGame: Boolean,
    val stamp: Long,
)

/** Aturan tampil: disembunyikan > ditambahkan manual > deteksi otomatis. */
fun AppItem.isVisible(show: Set<String>, hide: Set<String>): Boolean = when {
    packageName in hide -> false
    packageName in show -> true
    else -> autoGame
}

class GameRepository(private val context: Context) {

    private class Cached(val stamp: Long, val game: GameApp)

    private val cache = ConcurrentHashMap<String, Cached>()
    private val diskCacheDir: File by lazy {
        File(context.cacheDir, "backdrop_v3").apply { mkdirs() }
    }

    /** Memindai semua aplikasi yang punya ikon peluncur. Cepat, tanpa memuat bitmap. */
    suspend fun scanApps(): List<AppItem> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(launcherIntent, 0)

        resolved
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { info ->
                AppItem(
                    packageName = info.packageName,
                    label = info.loadLabel(pm).toString(),
                    autoGame = info.category == ApplicationInfo.CATEGORY_GAME ||
                        info.packageName in KnownGames.genres,
                    stamp = lastUpdate(pm, info.packageName),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun lastUpdate(pm: PackageManager, pkg: String): Long =
        try {
            pm.getPackageInfo(pkg, 0).lastUpdateTime
        } catch (e: PackageManager.NameNotFoundException) {
            0L
        }

    /** Membuat kartu game (ikon, warna, latar blur). Di-cache di RAM & disk sampai app diperbarui. */
    @Suppress("DEPRECATION")
    suspend fun toGames(items: List<AppItem>): List<GameApp> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        items.mapNotNull { item ->
            val hit = cache[item.packageName]
            if (hit != null && hit.stamp == item.stamp) return@mapNotNull hit.game
            try {
                val game = toGameApp(pm, pm.getApplicationInfo(item.packageName, 0), item.stamp)
                cache[item.packageName] = Cached(item.stamp, game)
                game
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun toGameApp(pm: PackageManager, info: ApplicationInfo, stamp: Long): GameApp {
        val drawable = info.loadIcon(pm)
        val icon = drawable.toBitmap(ICON_PX, ICON_PX)
        val backdropBmp = loadOrCreateBackdrop(info.packageName, stamp) {
            makeBackdrop(drawable.toBitmap(BACKDROP_SRC, BACKDROP_SRC))
        }
        return GameApp(
            packageName = info.packageName,
            label = info.loadLabel(pm).toString(),
            genre = KnownGames.genres[info.packageName] ?: "Game",
            accent = extractAccent(icon),
            icon = icon.asImageBitmap(),
            backdrop = backdropBmp.asImageBitmap(),
        )
    }

    private fun loadOrCreateBackdrop(pkg: String, stamp: Long, create: () -> Bitmap): Bitmap {
        val safeName = pkg.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(diskCacheDir, "${safeName}_${stamp}.jpg")
        if (file.exists()) {
            val decoded = runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull()
            if (decoded != null) return decoded
        }
        val bmp = create()
        // Simpan di disk agar pembukaan aplikasi berikutnya instan tanpa blur ulang di CPU
        runCatching {
            // Hapus cache lama milik paket yang sama
            diskCacheDir.listFiles { f -> f.name.startsWith("${safeName}_") && f.name != file.name }
                ?.forEach { it.delete() }
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
        }
        return bmp
    }

    private fun makeBackdrop(src: Bitmap): Bitmap {
        val margin = (src.width * ZOOM_MARGIN).toInt()
        val side = (src.width - margin * 2).coerceAtLeast(1)
        val zoomed = Bitmap.createBitmap(src, margin, margin, side, side)
        val work = Bitmap.createScaledBitmap(zoomed, BACKDROP_PX, BACKDROP_PX, true)
        return boxBlur(work, BLUR_RADIUS)
    }

    private fun boxBlur(src: Bitmap, radius: Int, passes: Int = 3): Bitmap {
        val w = src.width
        val h = src.height
        val a = IntArray(w * h)
        val b = IntArray(w * h)
        src.getPixels(a, 0, w, 0, 0, w, h)
        repeat(passes) {
            blurPass(a, b, w, h, radius, horizontal = true)
            blurPass(b, a, w, h, radius, horizontal = false)
        }
        return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun blurPass(
        src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean,
    ) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val step = if (horizontal) 1 else w
        val div = 2 * r + 1

        for (line in 0 until lines) {
            val base = if (horizontal) line * w else line
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val c = src[base + i.coerceIn(0, len - 1) * step]
                sa += c ushr 24
                sr += (c shr 16) and 0xFF
                sg += (c shr 8) and 0xFF
                sb += c and 0xFF
            }
            for (i in 0 until len) {
                dst[base + i * step] =
                    ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val add = src[base + (i + r + 1).coerceAtMost(len - 1) * step]
                val sub = src[base + (i - r).coerceAtLeast(0) * step]
                sa += (add ushr 24) - (sub ushr 24)
                sr += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
                sg += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
                sb += (add and 0xFF) - (sub and 0xFF)
            }
        }
    }

    private fun extractAccent(bitmap: Bitmap): Color {
        val palette = Palette.from(bitmap).maximumColorCount(10).generate()
        val rgb = palette.vibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: return FALLBACK

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        if (hsl[1] < 0.08f) return FALLBACK

        hsl[1] = hsl[1].coerceAtLeast(0.42f)
        hsl[2] = hsl[2].coerceIn(0.30f, 0.50f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private companion object {
        const val ICON_PX = 160
        const val BACKDROP_SRC = 256
        const val BACKDROP_PX = 128
        const val ZOOM_MARGIN = 0.20f
        const val BLUR_RADIUS = 6
        val FALLBACK = Color(0xFF1565C0)
    }
}
