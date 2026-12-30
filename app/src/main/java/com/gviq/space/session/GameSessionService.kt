package com.gviq.space.session

import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.gviq.space.MainActivity
import com.gviq.space.R
import com.gviq.space.data.OverlayItem
import com.gviq.space.data.OverlayScale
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
 *  2. otomatis pause timer & polling saat layar mati (ACTION_SCREEN_OFF),
 *  3. mencatat durasi bermain, rata-rata FPS, dan suhu puncak sesi,
 *  4. menampilkan overlay performa + mini panel cepat hanya saat game di layar,
 *  5. berhenti sendiri begitu game ditutup lalu menyimpan statistik.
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
    @Volatile private var screenInteractive = true

    private var fpsSum = 0L
    private var fpsSamples = 0
    private var peakTempC: Float? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    overlay?.hide()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        monitor = SystemMonitor(this)
        fps = FpsMeter(this)
        screenInteractive = getSystemService(PowerManager::class.java)?.isInteractive != false
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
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
        enterForeground(pkg)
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
        runCatching { unregisterReceiver(screenReceiver) }
        scope.cancel()
        AppState.serviceRunning = false
        super.onDestroy()
    }

    private fun beginSession(pkg: String) {
        if (gamePkg != null) finishSession(cancelLoop = true)
        gamePkg = pkg
        startedAt = System.currentTimeMillis()
        playedMs = 0L
        fpsSum = 0L
        fpsSamples = 0
        peakTempC = null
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
        val avgFps = if (fpsSamples > 0) (fpsSum / fpsSamples).toInt() else null
        PlayStats.get(this).addSession(pkg, startedAt, playedMs, avgFps, peakTempC)
        ActiveSession.clear(this)
        ShortcutHelper.update(this)
        gamePkg = null
    }

    private data class OverlayStyleKey(
        val items: Set<OverlayItem>,
        val opacity: Int,
        val scale: OverlayScale,
    )

    private suspend fun monitorLoop(pkg: String) {
        val usm = getSystemService(UsageStatsManager::class.java)

        var from = System.currentTimeMillis() - 3_000L
        var current: String? = null
        var seen = false
        var misses = 0
        var lastTick = SystemClock.elapsedRealtime()
        var lastFlush = lastTick
        var overlayShown = false
        var lastStyle: OverlayStyleKey? = null

        while (currentCoroutineContext().isActive) {
            val cycleStart = SystemClock.elapsedRealtime()

            // Jika layar sedang mati/terkunci: pause timer & hentikan polling dumpsys/sensor
            if (!screenInteractive) {
                lastTick = cycleStart
                from = System.currentTimeMillis() - 1_000L
                if (overlayShown) {
                    overlayShown = false
                    withContext(Dispatchers.Main) { overlay?.hide() }
                }
                delay(2_000L)
                continue
            }

            val settings = prefs.settings.value
            val wantOverlay = settings.overlayEnabled && Permissions.canDrawOverlays(this)
            val pollMs = settings.overlayRefreshSec.coerceIn(1, 3) * 1_000L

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
                val endMissLimit = if (pollMs >= 2_000L) 2 else END_MISSES
                val startMissLimit = if (pollMs >= 2_000L) 8 else START_MISSES
                if (misses >= (if (seen) endMissLimit else startMissLimit)) break
            }

            val showNow = wantOverlay && seen && current == pkg
            val styleKey = OverlayStyleKey(
                settings.overlayItems,
                settings.overlayOpacity,
                settings.overlayScale,
            )
            val styleChanged = lastStyle != null && styleKey != lastStyle
            if (showNow != overlayShown || (showNow && styleChanged)) {
                overlayShown = showNow
                lastStyle = styleKey
                withContext(Dispatchers.Main) {
                    if (showNow) {
                        val o = overlay ?: OverlayController(this@GameSessionService, prefs)
                        overlay = o
                        if (styleChanged) o.rebuild() else o.show()
                    } else {
                        overlay?.hide()
                    }
                }
            } else if (showNow) {
                lastStyle = styleKey
            }

            if (showNow) {
                val data = snapshot(pkg, settings.overlayItems, settings.tempWarningC)
                withContext(Dispatchers.Main) { overlay?.render(data) }
            }

            if (cycleStart - lastFlush >= 15_000L) {
                ActiveSession.flush(this, playedMs)
                lastFlush = cycleStart
            }

            val elapsed = SystemClock.elapsedRealtime() - cycleStart
            delay((pollMs - elapsed).coerceAtLeast(250L))
        }

        withContext(Dispatchers.Main) {
            finishSession(cancelLoop = false)
            stopSelf()
        }
    }

    private data class FgState(val pkg: String?, val lastTs: Long)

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

    private fun snapshot(pkg: String, items: Set<OverlayItem>, tempWarningC: Int): OverlayData {
        val sys = monitor.read()
        val fpsValue = if (OverlayItem.FPS in items) fps.read(pkg) else null

        if (fpsValue != null && fpsValue > 0) {
            fpsSum += fpsValue
            fpsSamples++
        }
        val t = sys.tempC
        if (t != null && (peakTempC == null || t > peakTempC!!)) {
            peakTempC = t
        }

        return OverlayData(
            tempC = t,
            tempSource = sys.tempSource,
            tempWarningC = tempWarningC,
            gpu = sys.gpuPercent,
            gpuClockMhz = sys.gpuClockMhz,
            fps = fpsValue,
            refreshHz = sys.displayRefreshHz,
            battery = sys.batteryPercent,
            charging = sys.charging,
            ramFreeGb = sys.ramFreeGb,
            sessionMs = playedMs,
            clock = clockFormat.format(Date()),
        )
    }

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
        private const val START_MISSES = 15
        private const val END_MISSES = 3

        fun startIntent(context: Context, pkg: String): Intent =
            Intent(context, GameSessionService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_PKG, pkg)
    }
}
