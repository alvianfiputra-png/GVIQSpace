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
    val start get() = t("MULAI", "START")
    val settings get() = t("Pengaturan", "Settings")
    val stats get() = t("Statistik", "Statistics")

    // ---- beranda ----
    val noGames get() = t("Tidak ada game terdeteksi.", "No games detected.")
    val noGamesHint get() = t("Tambahkan lewat Pengaturan › Kelola game.", "Add some in Settings › Manage games.")
    val hideGameTitle get() = t("Sembunyikan game?", "Hide this game?")
    fun hideGameText(name: String) = t(
        "\"$name\" akan disembunyikan dari daftar. Tampilkan lagi lewat Pengaturan › Kelola game.",
        "\"$name\" will be hidden from the list. Show it again in Settings › Manage games.",
    )
    val hide get() = t("Sembunyikan", "Hide")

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
        "Muncul hanya saat game dibuka dari GVIQ Space",
        "Only appears when a game is opened from GVIQ Space",
    )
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

    val secDnd get() = t("Jangan Ganggu", "Do Not Disturb")
    val dndAuto get() = t("DND otomatis", "Auto DND")
    val dndAutoSub get() = t(
        "Aktif saat GVIQ Space terbuka dan selama game berjalan",
        "On while GVIQ Space is open and during gameplay",
    )
    val dndLevel get() = t("Tingkat DND", "DND level")
    val dndPriority get() = t("Prioritas", "Priority")
    val dndAlarms get() = t("Hanya alarm", "Alarms only")
    val dndSilent get() = t("Senyap total", "Total silence")
    val dndNeedPerm get() = t("Butuh izin Akses Jangan Ganggu.", "Needs Do Not Disturb access.")

    val secDisplay get() = t("Tampilan", "Display")
    val waveMode get() = t("Gelombang latar", "Background waves")
    val waveOff get() = t("Mati", "Off")
    val waveCalm get() = t("Pelan", "Calm")
    val waveNormal get() = "Normal"
    val tilt get() = t("Kartu 3D miring", "3D tilted cards")
    val headerStats get() = t("GPU dan suhu di header", "GPU and temp in header")

    val secSound get() = t("Suara dan getar", "Sound and haptics")
    val soundFx get() = t("Efek suara", "Sound effects")
    val haptic get() = t("Getar", "Haptic feedback")

    val secController get() = "Controller"
    val controllerEnable get() = t("Kontrol dengan controller", "Control with controller")
    val controllerEnableSub get() = t(
        "D-pad atau stik untuk memilih, A untuk mulai, B untuk kembali, Start untuk pengaturan",
        "D-pad or stick to select, A to start, B to go back, Start for settings",
    )

    val secPermissions get() = t("Izin", "Permissions")
    val permOverlay get() = t("Tampil di atas aplikasi lain", "Display over other apps")
    val permOverlayDesc get() = t("Untuk overlay saat bermain", "For the in-game overlay")
    val permUsage get() = t("Akses penggunaan", "Usage access")
    val permUsageDesc get() = t(
        "Mendeteksi game yang sedang berjalan dan menghitung durasi dengan akurat",
        "Detects the running game and counts play time accurately",
    )
    val permDnd get() = t("Akses Jangan Ganggu", "Do Not Disturb access")
    val permDndDesc get() = t("Untuk DND otomatis", "For auto DND")
    val permNotif get() = t("Notifikasi", "Notifications")
    val permNotifDesc get() = t("Untuk notifikasi sesi game", "For the game session notification")
    val granted get() = t("Diberikan", "Granted")
    val notGranted get() = t("Belum", "Not yet")
    val grant get() = t("Beri izin", "Grant")

    val secFps get() = t("FPS (opsional)", "FPS (optional)")
    val fpsInfo get() = t(
        "FPS game lain hanya bisa dibaca jika izin DUMP diberikan lewat ADB. Salin perintah ini lalu jalankan dari komputer. Tanpa itu, FPS tampil sebagai \"—\".",
        "Another app's FPS can only be read if the DUMP permission is granted via ADB. Copy this command and run it from a computer. Without it, FPS shows \"—\".",
    )
    val copyCommand get() = t("Salin perintah", "Copy command")
    val copied get() = t("Tersalin", "Copied")

    val secAbout get() = t("Tentang", "About")
    fun aboutText(version: String) = t(
        "GVIQ Space v$version. Proyek tidak resmi, tidak berafiliasi dengan vivo atau iQOO.",
        "GVIQ Space v$version. Unofficial project, not affiliated with vivo or iQOO.",
    )

    // ---- kelola game ----
    val searchHint get() = t("Cari aplikasi", "Search apps")
    val secDetected get() = t("Game terdeteksi", "Detected games")
    val secOthers get() = t("Aplikasi lain", "Other apps")

    // ---- dialog awal ----
    val setupTitle get() = t("Aktifkan fitur lengkap", "Enable all features")
    val setupBody get() = t(
        "Beberapa fitur butuh izin khusus: overlay, durasi bermain yang akurat, dan DND otomatis. Anda bisa mengaturnya sekarang di Pengaturan.",
        "Some features need special permissions: overlay, accurate play time and auto DND. You can set them up now in Settings.",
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
