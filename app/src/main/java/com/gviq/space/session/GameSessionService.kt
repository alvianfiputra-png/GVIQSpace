package com.gviq.space.session

import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.gviq.space.MainActivity
import com.gviq.space.R
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.PlayStats
import com.gviq.space.data.Prefs
import com.gviq.space.data.SystemMonitor
import com.gviq.space.i18n.Strings
import com.gviq.space.system.ActiveSession
import com.gviq.space.system.AppState
import com.gviq.space.system.Permissions
import com.gviq.space.system.ShortcutHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Berjalan hanya saat game dibuka dari GVIQ Space. Tugasnya:
 *  1. mendeteksi game yang sedang di layar (lewat Akses penggunaan),
 *  2. menghitung durasi bermain yang akurat,
 *  3. menampilkan overlay performa (FPS, GPU, suhu, baterai, RAM, jam) hanya saat game di layar,
 *  4. berhenti sendiri begitu game ditutup lalu menyimpan statistik.
 */
class GameSessionService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null
    private var overlay: OverlayController? = null
    private lateinit var prefs: Prefs
    private lateinit var monitor: SystemMonitor
    private lateinit var fps: FpsMeter
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var gamePkg: String? = null
    private var startedAt = 0L
    @Volatile private var playedMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        monitor = SystemMonitor(this)
        fps = FpsMeter(this)
        AppState.serviceRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            finishSession(cancelLoop = true)
            stopSelf()
            return START_NOT_STICKY
        }

        val pkg = intent?.getStringExtra(EXTRA_PKG)
        enterForeground(pkg)   // wajib segera setelah startForegroundService()
        if (action != ACTION_START || pkg == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        beginSession(pkg)
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.reposition()
    }

    override fun onDestroy() {
        finishSession(cancelLoop = true)
        overlay?.destroy()
        overlay = null
        scope.cancel()
        AppState.serviceRunning = false
        super.onDestroy()
    }

    // ---- sesi ----

    private fun beginSession(pkg: String) {
        if (gamePkg != null) finishSession(cancelLoop = true)
        gamePkg = pkg
        startedAt = System.currentTimeMillis()
        playedMs = 0L
        fps.reset()
        ActiveSession.save(this, pkg, startedAt, 0L)
        loop = scope.launch { monitorLoop(pkg) }
    }

    private fun finishSession(cancelLoop: Boolean) {
        val pkg = gamePkg ?: return
        if (cancelLoop) loop?.cancel()
        loop = null
        overlay?.hide()
        fps.reset()
        PlayStats.get(this).addSession(pkg, startedAt, playedMs)
        ActiveSession.clear(this)
        ShortcutHelper.update(this)
        gamePkg = null
    }

    private suspend fun monitorLoop(pkg: String) {
        val usm = getSystemService(UsageStatsManager::class.java)

        var from = System.currentTimeMillis() - 3_000L
        var current: String? = null
        var seen = false
        var misses = 0
        var lastTick = SystemClock.elapsedRealtime()
        var lastFlush = lastTick
        var overlayShown = false
        var lastItems: Set<OverlayItem> = emptySet()

        while (currentCoroutineContext().isActive) {
            val cycleStart = SystemClock.elapsedRealtime()
            val settings = prefs.settings.value
            val wantOverlay = settings.overlayEnabled && Permissions.canDrawOverlays(this)

            val nowW = System.currentTimeMillis()
            val fgResult = foreground(usm, from, nowW, current)
            current = fgResult.pkg
            from = if (fgResult.lastTs > 0L) {
                fgResult.lastTs + 1L
            } else {
                (nowW - 1_500L).coerceAtLeast(from)
            }

            val dt = cycleStart - lastTick
            lastTick = cycleStart

            if (current == pkg) {
                seen = true
                misses = 0
                if (dt > 0L) playedMs += dt
            } else {
                misses++
                if (misses >= (if (seen) END_MISSES else START_MISSES)) break
            }

            val showNow = wantOverlay && seen && current == pkg
            val itemsChanged = settings.overlayItems != lastItems
            if (showNow != overlayShown || (showNow && itemsChanged)) {
                overlayShown = showNow
                lastItems = settings.overlayItems
                withContext(Dispatchers.Main) {
                    if (showNow) {
                        val o = overlay ?: OverlayController(this@GameSessionService, prefs)
                        overlay = o
                        if (itemsChanged) o.rebuild() else o.show()
                    } else {
                        overlay?.hide()
                    }
                }
            }

            if (showNow) {
                val data = snapshot(pkg, settings.overlayItems)
                withContext(Dispatchers.Main) { overlay?.render(data) }
            }

            if (cycleStart - lastFlush >= 15_000L) {
                ActiveSession.flush(this, playedMs)
                lastFlush = cycleStart
            }

            // Kompensasi durasi baca sensor / dumpsys agar interval sampling tetap stabil ~1 Hz
            val elapsed = SystemClock.elapsedRealtime() - cycleStart
            delay((POLL_MS - elapsed).coerceAtLeast(250L))
        }

        withContext(Dispatchers.Main) {
            finishSession(cancelLoop = false)
            stopSelf()
        }
    }

    private data class FgState(val pkg: String?, val lastTs: Long)

    /** Mengikuti perpindahan aplikasi di layar lewat event penggunaan. */
    private fun foreground(usm: UsageStatsManager, from: Long, to: Long, previous: String?): FgState {
        var cur = previous
        var lastTs = 0L
        val events = runCatching { usm.queryEvents(from, to) }.getOrNull() ?: return FgState(cur, lastTs)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.timeStamp > lastTs) lastTs = e.timeStamp
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> cur = e.packageName
                UsageEvents.Event.ACTIVITY_PAUSED -> if (e.packageName == cur) cur = null
            }
        }
        return FgState(cur, lastTs)
    }

    private fun snapshot(pkg: String, items: Set<OverlayItem>): OverlayData {
        val sys = monitor.read()
        val fpsValue = if (OverlayItem.FPS in items) fps.read(pkg) else null

        return OverlayData(
            tempC = sys.tempC,
            tempSource = sys.tempSource,
            gpu = sys.gpuPercent,
            gpuClockMhz = sys.gpuClockMhz,
            fps = fpsValue,
            refreshHz = sys.displayRefreshHz,
            battery = sys.batteryPercent,
            charging = sys.charging,
            ramFreeGb = sys.ramFreeGb,
            clock = clockFormat.format(Date()),
        )
    }

    // ---- notifikasi (wajib untuk foreground service) ----

    private fun enterForeground(pkg: String?) {
        val s = Strings(prefs.settings.value.language)
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(s.notifChannel)
                .build(),
        )

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, GameSessionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bolt)
            .setContentTitle("GVIQ Space")
            .setContentText(s.notifText(if (pkg != null) appLabel(pkg) else ""))
            .setContentIntent(open)
            .addAction(0, s.notifStop, stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        ServiceCompat.startForeground(
            this, NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
        )
    }

    @Suppress("DEPRECATION")
    private fun appLabel(pkg: String): String =
        try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }

    companion object {
        const val ACTION_START = "com.gviq.space.action.START_SESSION"
        const val ACTION_STOP = "com.gviq.space.action.STOP_SESSION"
        const val EXTRA_PKG = "pkg"

        private const val CHANNEL_ID = "gviq_session"
        private const val NOTIF_ID = 1001
        private const val POLL_MS = 1_000L
        private const val START_MISSES = 15   // maksimal ±15 detik menunggu game muncul
        private const val END_MISSES = 3      // game di luar layar ±3 detik = sesi selesai

        fun startIntent(context: Context, pkg: String): Intent =
            Intent(context, GameSessionService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_PKG, pkg)
    }
}
