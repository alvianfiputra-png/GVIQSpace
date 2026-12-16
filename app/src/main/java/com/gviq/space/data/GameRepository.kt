package com.gviq.space.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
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

class GameRepository(private val context: Context) {

    suspend fun loadGames(): List<GameApp> = withContext(Dispatchers.Default) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(launcherIntent, 0)

        resolved
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName }
            .filter {
                it.category == ApplicationInfo.CATEGORY_GAME ||
                    it.packageName in KnownGames.genres
            }
            .distinctBy { it.packageName }
            .map { toGameApp(pm, it) }
            .sortedBy { it.label.lowercase() }
    }

    private fun toGameApp(pm: PackageManager, info: ApplicationInfo): GameApp {
        val icon = info.loadIcon(pm).toBitmap(ICON_PX, ICON_PX)
        return GameApp(
            packageName = info.packageName,
            label = info.loadLabel(pm).toString(),
            genre = KnownGames.genres[info.packageName] ?: "Lainnya",
            accent = extractAccent(icon),
            icon = icon.asImageBitmap(),
            backdrop = makeBackdrop(icon).asImageBitmap(),
        )
    }

    /** Potong bagian tengah logo (zoom), lalu kecilkan. Saat dibentangkan jadi halus seperti blur,
     *  tanpa efek blur yang mahal. Ukurannya hanya ±2 KB per game. */
    private fun makeBackdrop(src: Bitmap): Bitmap {
        val margin = (src.width * 0.30f).toInt()
        val side = src.width - margin * 2
        val zoomed = Bitmap.createBitmap(src, margin, margin, side, side)
        return Bitmap.createScaledBitmap(zoomed, 24, 24, true)
    }

    /** Ambil warna dominan, lalu rapikan agar tidak terlalu pucat/terang/gelap. */
    private fun extractAccent(bitmap: Bitmap): Color {
        val palette = Palette.from(bitmap).maximumColorCount(10).generate()
        val rgb = palette.vibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: return FALLBACK

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        if (hsl[1] < 0.08f) return FALLBACK // ikon abu-abu/putih/hitam

        hsl[1] = hsl[1].coerceAtLeast(0.40f)
        hsl[2] = hsl[2].coerceIn(0.30f, 0.50f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private companion object {
        const val ICON_PX = 160
        val FALLBACK = Color(0xFF1565C0)
    }
}
