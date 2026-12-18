package com.gviq.space.system

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import com.gviq.space.MainActivity
import com.gviq.space.data.PlayStats

/** Shortcut di ikon aplikasi: 3 game dengan total durasi bermain terbanyak. */
object ShortcutHelper {

    const val ACTION_LAUNCH_GAME = "com.gviq.space.action.LAUNCH_GAME"
    const val EXTRA_PKG = "pkg"

    @Suppress("DEPRECATION")
    fun update(context: Context) {
        val app = context.applicationContext
        val pm = app.packageManager

        val top = PlayStats.get(app).data.value.entries
            .filter { it.value.total > 0L }
            .sortedByDescending { it.value.total }
            .take(3)

        val shortcuts = top.mapIndexedNotNull { index, entry ->
            val pkg = entry.key
            try {
                if (pm.getLaunchIntentForPackage(pkg) == null) return@mapIndexedNotNull null
                val label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                val icon = IconCompat.createWithBitmap(pm.getApplicationIcon(pkg).toBitmap(192, 192))
                val intent = Intent(app, MainActivity::class.java)
                    .setAction(ACTION_LAUNCH_GAME)
                    .putExtra(EXTRA_PKG, pkg)
                ShortcutInfoCompat.Builder(app, "play_$pkg")
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(icon)
                    .setIntent(intent)
                    .setRank(index)
                    .build()
            } catch (e: Exception) {
                null
            }
        }

        try {
            ShortcutManagerCompat.setDynamicShortcuts(app, shortcuts)
        } catch (e: Exception) {
            // launcher tidak mendukung shortcut dinamis
        }
    }
}
