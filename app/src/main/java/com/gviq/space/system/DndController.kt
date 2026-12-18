package com.gviq.space.system

import android.app.NotificationManager
import android.content.Context
import com.gviq.space.data.Prefs

/**
 * DND aktif selama GVIQ Space terlihat atau ada game yang dibuka darinya,
 * lalu dikembalikan ke pengaturan semula. Butuh izin Akses Jangan Ganggu.
 */
object DndController {

    private fun store(c: Context) =
        c.applicationContext.getSharedPreferences("gviq_dnd", Context.MODE_PRIVATE)

    fun sync(context: Context) {
        val app = context.applicationContext
        val nm = app.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return

        val s = Prefs.get(app).settings.value
        val desired = s.dndEnabled && (AppState.gvIqVisible || AppState.sessionActive)
        val sp = store(app)
        val applied = sp.getBoolean("applied", false)

        try {
            if (desired) {
                if (!applied) {
                    sp.edit()
                        .putBoolean("applied", true)
                        .putInt("prev", nm.currentInterruptionFilter)
                        .apply()
                }
                if (nm.currentInterruptionFilter != s.dndLevel.filter) {
                    nm.setInterruptionFilter(s.dndLevel.filter)
                }
            } else if (applied) {
                val prev = sp.getInt("prev", NotificationManager.INTERRUPTION_FILTER_ALL)
                val restore =
                    if (prev == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) {
                        NotificationManager.INTERRUPTION_FILTER_ALL
                    } else {
                        prev
                    }
                nm.setInterruptionFilter(restore)
                sp.edit().putBoolean("applied", false).apply()
            }
        } catch (e: SecurityException) {
            // izin dicabut saat aplikasi berjalan
        }
    }
}
