package com.gviq.space.system

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.gviq.space.session.GameSessionService

/** Satu-satunya pintu untuk membuka game dari GVIQ Space (tombol MULAI, controller, shortcut). */
object GameLauncher {

    fun start(context: Context, pkg: String): Boolean {
        val app = context.applicationContext
        val launch = app.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        val now = System.currentTimeMillis()

        // Dengan akses penggunaan, service memantau game (overlay, durasi akurat, DND selama main).
        var tracked = false
        if (Permissions.hasUsageAccess(app)) {
            ActiveSession.save(app, pkg, now, 0L)
            AppState.sessionActive = true
            tracked = try {
                ContextCompat.startForegroundService(app, GameSessionService.startIntent(app, pkg))
                true
            } catch (e: Exception) {
                false
            }
        }
        if (!tracked) {
            // Cadangan: durasi dihitung saat pengguna kembali ke GVIQ Space.
            AppState.sessionActive = false
            ActiveSession.save(app, pkg, now, 0L)
        }
        DndController.sync(app)

        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return true
    }
}
