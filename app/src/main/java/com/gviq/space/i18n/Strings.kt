package com.gviq.space.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.gviq.space.data.Lang
import java.util.Locale

/** Semua teks aplikasi dalam Bahasa Indonesia dan English. Ganti bahasa langsung berlaku. */
class Strings(val lang: Lang) {

    private fun t(id: String, en: String): String = if (lang == Lang.ID) id else en

    val locale: Locale get() = Locale(lang.tag)

    // ---- umum ----
    val back get() = t("Kembali", "Back")
    val cancel get() = t("Batal", "Cancel")
    val close get() = t("Tutup", "Close")
    val clear get() = t("Hapus", "Clear")
    val start get() = t("MULAI", "PLAY")
    val settings get() = t("Pengaturan", "Settings")
    val stats get() = t("Statistik", "Statistics")
    val tagline get() = t("PELUNCUR GAME", "GAME LAUNCHER")

    // ---- beranda ----
    val noGames get() = t("Tidak ada game terdeteksi", "No games detected")
    val noGamesHint get() = t("Tambahkan lewat tombol + atau Pengaturan › Kelola game.", "Add games via + or Settings › Manage games.")
    val hideGameTitle get() = t("Sembunyikan game?", "Hide this game?")
    fun hideGameText(name: String) = t(
        "\"$name\" akan disembunyikan dari daftar. Tampilkan lagi lewat Pengaturan › Kelola game.",
        "\"$name\" will be hidden from the list. Show it again in Settings › Manage games.",
    )
    val hide get() = t("Sembunyikan", "Hide")
    val controllerHint get() = t("◀▶ Pilih  ·  A Mulai  ·  Start Atur", "◀▶ Select  ·  A Play  ·  Start Settings")
    val neverPlayed get() = t("Baru", "New")

    // ---- controller ----
    val controllerTitle get() = t("Controller terhubung", "Controller connected")
    fun controllerBattery(p: Int) = t("Baterai $p%", "Battery $p%")
    val controllerBody get() = t(
        "Android tidak mengizinkan aplikasi memutus Bluetooth secara langsung. Buka pengaturan Bluetooth untuk memutuskan, atau cabut kabelnya jika controller berkabel.",
        "Android doesn't let apps disconnect Bluetooth directly. Open Bluetooth settings to disconnect, or unplug the cable for wired controllers.",
    )
    val openBluetooth get() = t("Putuskan lewat Bluetooth", "Disconnect via Bluetooth")
    val ignoreController get() = t("Abaikan di GVIQ Space", "Ignore in GVIQ Space")

    // ---- statistik ----
    val statsTitle get() = t("Statistik bermain", "Play statistics")
    val range7 get() = t("7 hari", "7 days")
    val rangeAll get() = t("Semua", "All time")
    val totalTime get() = t("Total waktu", "Total time")
    val sessionsLabel get() = t("Sesi", "Sessions")
    val topGame get() = t("Game teratas", "Top game")
    val last7Days get() = t("7 hari terakhir", "Last 7 days")
    val noStats get() = t(
        "Belum ada data bermain.\nMainkan game lewat GVIQ Space.",
        "No play data yet.\nPlay a game from GVIQ Space.",
    )
    fun sessionsCount(n: Int) = t("$n sesi", if (n == 1) "1 session" else "$n sessions")
    val statsNote get() = t(
        "Durasi dihitung dari game yang dibuka lewat GVIQ Space. Beri izin Akses penggunaan agar lebih akurat.",
        "Time is counted for games opened from GVIQ Space. Grant Usage access for better accuracy.",
    )

    // ---- pengaturan ----
    val secLanguage get() = t("Bahasa", "Language")
    val langId get() = "Indonesia"
    val langEn get() = "English"

    val secGames get() = t("Game", "Games")
    val manageGames get() = t("Kelola game", "Manage games")
    val manageGamesSub get() = t("Tambah atau sembunyikan game", "Add or hide games")

    val secOverlay get() = t("Overlay saat bermain", "In-game overlay")
    val overlayEnable get() = t("Tampilkan overlay", "Show overlay")
    val overlayEnableSub get() = t(
        "Muncul otomatis saat game dibuka dari GVIQ Space",
        "Appears automatically when a game is opened from GVIQ Space",
    )
    val overlayPreview get() = t("Pratinjau", "Preview")
    val overlayItems get() = t("Isi overlay", "Overlay content")
    val itemTemp get() = t("Suhu", "Temp")
    val itemFps get() = "FPS"
    val itemGpu get() = "GPU"
    val itemBattery get() = t("Baterai", "Battery")
    val itemRam get() = "RAM"
    val itemClock get() = t("Jam", "Clock")
    val overlayPos get() = t("Posisi overlay", "Overlay position")
    val posTop get() = t("Atas", "Top")
    val posBottom get() = t("Bawah", "Bottom")
    val overlayCollapsedStart get() = t("Mulai dalam keadaan disembunyikan", "Start collapsed")
    val overlayNeedPerm get() = t(
        "Butuh izin: tampil di atas aplikasi lain dan akses penggunaan.",
        "Needs permissions: display over other apps and usage access.",
    )

    val secDisplay get() = t("Tampilan", "Display")
    val waveMode get() = t("Gelombang latar", "Background waves")
    val waveOff get() = t("Mati", "Off")
    val waveCalm get() = t("Pelan", "Calm")
    val waveNormal get() = "Normal"
    val tilt get() = t("Kartu 3D miring", "3D tilted cards")
    val headerStats get() = t("Statistik di header", "Live stats in header")

    val secSound get() = t("Suara dan getar", "Sound and haptics")
    val soundFx get() = t("Efek suara", "Sound effects")
    val haptic get() = t("Getar", "Haptic feedback")

    val secController get() = "Controller"
    val controllerEnable get() = t("Kontrol dengan controller", "Control with controller")
    val controllerEnableSub get() = t(
        "D-pad atau stik untuk memilih, A untuk mulai, B untuk kembali, Start untuk pengaturan",
        "D-pad or stick to select, A to play, B to go back, Start for settings",
    )

    val secPermissions get() = t("Izin", "Permissions")
    val permOverlay get() = t("Tampil di atas aplikasi lain", "Display over other apps")
    val permOverlayDesc get() = t("Untuk overlay performa saat bermain", "For the in-game performance overlay")
    val permUsage get() = t("Akses penggunaan", "Usage access")
    val permUsageDesc get() = t(
        "Mendeteksi game yang sedang berjalan dan menghitung durasi dengan akurat",
        "Detects the running game and tracks play time accurately",
    )
    val permNotif get() = t("Notifikasi", "Notifications")
    val permNotifDesc get() = t("Untuk notifikasi sesi game", "For the game session notification")
    val granted get() = t("Diberikan", "Granted")
    val notGranted get() = t("Belum", "Not yet")
    val grant get() = t("Beri izin", "Grant")

    val secFps get() = t("Sensor & FPS akurat", "Sensors & accurate FPS")
    val diagDisplay get() = t("Refresh rate layar", "Display refresh rate")
    val diagGpu get() = t("Sensor GPU", "GPU sensor")
    val diagTemp get() = t("Sensor suhu", "Temp sensor")
    val diagRam get() = t("RAM tersedia", "Available RAM")
    val diagCpu get() = t("Beban CPU", "CPU load")
    val diagUnavailable get() = t("Dibatasi sistem", "Restricted by OS")
    val fpsInfo get() = t(
        "FPS membaca frame asli dari SurfaceFlinger (dengan fallback gfxinfo). Diperlukan izin DUMP sekali lewat ADB. Tanpa izin ini, FPS tampil \"—\".",
        "FPS reads real frames from SurfaceFlinger (with gfxinfo fallback). Requires the DUMP permission granted once via ADB. Without it, FPS shows \"—\".",
    )
    val copyCommand get() = t("Salin perintah", "Copy command")
    val copied get() = t("Tersalin", "Copied")

    val secAbout get() = t("Tentang", "About")
    fun aboutText(version: String) = t(
        "GVIQ Space v$version · Proyek tidak resmi, tidak berafiliasi dengan vivo atau iQOO.",
        "GVIQ Space v$version · Unofficial project, not affiliated with vivo or iQOO.",
    )

    // ---- kelola game ----
    val searchHint get() = t("Cari aplikasi...", "Search apps...")
    val secDetected get() = t("Game terdeteksi", "Detected games")
    val secOthers get() = t("Aplikasi lain", "Other apps")
    val addedManual get() = t("Ditambah", "Added")
    val hiddenManual get() = t("Disembunyikan", "Hidden")

    // ---- dialog awal ----
    val setupTitle get() = t("Aktifkan fitur lengkap", "Enable all features")
    val setupBody get() = t(
        "Beberapa fitur butuh izin khusus: overlay performa dan pelacakan durasi bermain yang akurat. Anda bisa mengaturnya sekarang di Pengaturan.",
        "Some features need special permissions: performance overlay and accurate play time tracking. You can set them up now in Settings.",
    )
    val setupOpen get() = t("Buka Pengaturan", "Open Settings")
    val setupLater get() = t("Nanti", "Later")

    // ---- overlay dan notifikasi ----
    val overlayTemp get() = t("SUHU", "TEMP")
    val overlayHide get() = t("Sembunyikan overlay", "Hide overlay")
    val notifChannel get() = t("Sesi game", "Game session")
    fun notifText(game: String) = t("Memantau: $game", "Monitoring: $game")
    val notifStop get() = t("Hentikan", "Stop")

    // ---- format ----
    fun duration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            h > 0 -> t("${h}j ${m}m", "${h}h ${m}m")
            totalMin > 0 -> "${m}m"
            else -> "<1m"
        }
    }

    fun durationShort(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            h >= 10 -> t("${h}j", "${h}h")
            h > 0 -> t("${h}j ${m}m", "${h}h ${m}m")
            totalMin > 0 -> "${m}m"
            else -> "<1m"
        }
    }

    fun ago(ts: Long, now: Long = System.currentTimeMillis()): String {
        val mins = (now - ts) / 60_000
        val hours = mins / 60
        val days = hours / 24
        return when {
            mins < 1 -> t("baru saja", "just now")
            mins < 60 -> t("$mins mnt lalu", "$mins min ago")
            hours < 24 -> t("$hours jam lalu", "$hours h ago")
            days == 1L -> t("kemarin", "yesterday")
            else -> t("$days hari lalu", "$days days ago")
        }
    }
}

val LocalStrings = staticCompositionLocalOf { Strings(Lang.ID) }
