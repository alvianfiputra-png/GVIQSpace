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
    val reset get() = t("Reset", "Reset")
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

    // ---- controller ----
    val controllerTitle get() = t("Controller terhubung", "Controller connected")
    fun controllerBattery(p: Int) = t("Baterai $p%", "Battery $p%")
    val controllerBody get() = t(
        "Android tidak mengizinkan aplikasi memutus Bluetooth secara langsung. Buka pengaturan Bluetooth untuk memutuskan, atau cabut kabelnya jika controller berkabel.",
        "Android doesn't let apps disconnect Bluetooth directly. Open Bluetooth settings to disconnect, or unplug the cable for wired controllers.",
    )
    val openBluetooth get() = t("Putuskan lewat Bluetooth", "Disconnect via Bluetooth")
    val ignoreController get() = t("Abaikan di GVIQ Space", "Ignore in GVIQ Space")

    // ---- statistik (ringkas) ----
    val statsTitle get() = t("Statistik", "Statistics")
    val range7 get() = t("7 hari", "7 days")
    val rangeAll get() = t("Semua", "All")
    val totalTime get() = t("Total", "Total")
    val sessionsLabel get() = t("Sesi", "Sessions")
    val topGame get() = t("Favorit", "Top game")
    val last7Days get() = t("7 hari terakhir", "Last 7 days")
    val noStats get() = t(
        "Belum ada riwayat bermain.",
        "No play history yet.",
    )
    val statsNote get() = t(
        "Aktifkan Akses penggunaan agar durasi lebih akurat.",
        "Enable Usage access for more accurate play time.",
    )

    // ---- tab pengaturan ----
    val tabGeneral get() = t("Umum", "General")
    val tabOverlay get() = "Overlay"
    val tabDisplay get() = t("Tampilan", "Display")
    val tabAudio get() = t("Audio", "Audio")
    val tabController get() = "Controller"
    val tabSystem get() = t("Izin & Sensor", "System")

    // ---- pengaturan: umum ----
    val secLanguage get() = t("Bahasa", "Language")
    val langId get() = "Indonesia"
    val langEn get() = "English"

    val secGames get() = t("Pustaka game", "Game library")
    val gameSort get() = t("Urutkan game", "Sort games")
    val sortLast get() = t("Terakhir main", "Last played")
    val sortMost get() = t("Terlama", "Most played")
    val sortName get() = "A–Z"
    val manageGames get() = t("Kelola game", "Manage games")
    val manageGamesSub get() = t("Tambah atau sembunyikan aplikasi", "Add or hide apps")

    val keepScreenOn get() = t("Layar tetap menyala", "Keep screen on")
    val keepScreenOnSub get() = t(
        "Cegah layar mati saat berada di GVIQ Space",
        "Prevent screen timeout while browsing GVIQ Space",
    )

    val secData get() = t("Data & reset", "Data & reset")
    val resetStats get() = t("Hapus statistik bermain", "Clear play statistics")
    val resetStatsSub get() = t("Kosongkan semua riwayat durasi dan sesi", "Remove all recorded time and sessions")
    val resetStatsTitle get() = t("Hapus semua statistik?", "Clear all statistics?")
    val resetStatsBody get() = t(
        "Seluruh data durasi bermain akan dihapus permanen.",
        "All recorded play time and sessions will be permanently deleted.",
    )
    val resetSettings get() = t("Reset pengaturan", "Reset settings")
    val resetSettingsSub get() = t("Kembalikan opsi ke bawaan (daftar game aman)", "Restore defaults (keeps your game list)")
    val resetSettingsTitle get() = t("Reset semua pengaturan?", "Reset all settings?")
    val resetSettingsBody get() = t(
        "Pengaturan overlay, tampilan, dan audio kembali ke bawaan.",
        "Overlay, display, and audio settings will return to defaults.",
    )
    val exportBackup get() = t("Ekspor backup (JSON)", "Export backup (JSON)")
    val exportBackupSub get() = t("Simpan pengaturan, daftar game, & statistik", "Save settings, game list & stats")
    val importBackup get() = t("Impor backup (JSON)", "Import backup (JSON)")
    val importBackupSub get() = t("Pulihkan data dari file backup sebelumnya", "Restore data from a backup file")
    val backupOk get() = t("Backup berhasil disimpan", "Backup saved")
    val restoreOk get() = t("Data berhasil dipulihkan", "Data restored")
    val backupFail get() = t("Gagal memproses file backup", "Failed to process backup file")

    // ---- pengaturan: overlay ----
    val secOverlay get() = t("Overlay saat bermain", "In-game overlay")
    val overlayEnable get() = t("Tampilkan overlay", "Show overlay")
    val overlayEnableSub get() = t(
        "Muncul otomatis saat game dibuka dari GVIQ Space",
        "Appears automatically when a game is opened from GVIQ Space",
    )
    val overlayPreview get() = t("Pratinjau langsung", "Live preview")
    val overlayItems get() = t("Isi overlay", "Overlay content")
    val itemTemp get() = t("Suhu", "Temp")
    val itemFps get() = "FPS"
    val itemGpu get() = "GPU"
    val itemBattery get() = t("Baterai", "Battery")
    val itemRam get() = "RAM"
    val itemClock get() = t("Jam", "Clock")
    val overlayPos get() = t("Posisi default", "Default position")
    val posTop get() = t("Atas", "Top")
    val posBottom get() = t("Bawah", "Bottom")
    val overlayCollapsedStart get() = t("Mulai diciutkan", "Start collapsed")
    val overlayOpacity get() = t("Transparansi latar", "Background opacity")
    val overlayScale get() = t("Ukuran overlay", "Overlay size")
    val scaleCompact get() = t("Ringkas", "Compact")
    val scaleNormal get() = "Normal"
    val scaleLarge get() = t("Besar", "Large")
    val overlayRefresh get() = t("Interval pembaruan", "Refresh interval")
    val tempWarn get() = t("Peringatan suhu panas", "High temp warning")
    val warnOff get() = t("Mati", "Off")
    val overlayNeedPerm get() = t(
        "Butuh izin: tampil di atas aplikasi lain dan akses penggunaan.",
        "Needs permissions: display over other apps and usage access.",
    )

    // ---- pengaturan: tampilan ----
    val secDisplay get() = t("Tampilan", "Display")
    val waveMode get() = t("Gelombang latar", "Background waves")
    val waveOff get() = t("Mati", "Off")
    val waveCalm get() = t("Pelan", "Calm")
    val waveNormal get() = "Normal"
    val tilt get() = t("Kartu 3D miring", "3D tilted cards")
    val tiltSub get() = t("Efek perspektif miring saat menggeser carousel", "Perspective tilt effect while scrolling carousel")
    val headerStats get() = t("Statistik di header", "Live stats in header")
    val headerStatsSub get() = t("Tampilkan GPU, suhu, RAM, dan Hz di atas beranda", "Show GPU, temp, RAM, and Hz on home header")

    // ---- pengaturan: audio ----
    val secSound get() = t("Suara dan getar", "Sound and haptics")
    val soundFx get() = t("Efek suara", "Sound effects")
    val soundFxSub get() = t("Audio stereo saat loading, klik, geser, dan mulai game", "Stereo audio on load, click, swipe, and game launch")
    val soundVolume get() = t("Volume efek suara", "SFX volume")
    val testSfx get() = t("Uji efek suara", "Preview sound effects")
    val sfxEnterLabel get() = t("Loading", "Load")
    val sfxClickLabel get() = t("Klik", "Click")
    val sfxSwipeLabel get() = t("Geser", "Swipe")
    val sfxLaunchLabel get() = t("Masuk game", "Launch")
    val haptic get() = t("Getar halus", "Haptic feedback")
    val hapticSub get() = t("Getaran saat geser kartu dan menekan mulai", "Subtle vibration when swiping and launching games")

    // ---- pengaturan: controller ----
    val secController get() = "Controller"
    val controllerEnable get() = t("Kontrol dengan controller", "Control with controller")
    val controllerEnableSub get() = t(
        "Gunakan gamepad kabel atau Bluetooth untuk navigasi",
        "Use a wired or Bluetooth gamepad to navigate",
    )
    val controllerMapTitle get() = t("Pemetaan tombol", "Button mapping")
    val mapNav get() = t("Pilih game", "Select game")
    val mapConfirm get() = t("Mulai game", "Launch game")
    val mapBack get() = t("Kembali", "Go back")
    val mapSettings get() = t("Buka pengaturan", "Open settings")
    val mapStats get() = t("Buka statistik", "Open statistics")

    // ---- pengaturan: izin & sensor ----
    val secPermissions get() = t("Izin", "Permissions")
    val permOverlay get() = t("Tampil di atas aplikasi lain", "Display over other apps")
    val permOverlayDesc get() = t("Untuk overlay performa saat bermain", "For the in-game performance overlay")
    val permUsage get() = t("Akses penggunaan", "Usage access")
    val permUsageDesc get() = t(
        "Deteksi game aktif dan durasi akurat",
        "Detect running game and track accurate duration",
    )
    val permNotif get() = t("Notifikasi", "Notifications")
    val permNotifDesc get() = t("Untuk notifikasi sesi game", "For the game session notification")
    val granted get() = t("Aktif", "Granted")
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
        "FPS membaca frame asli dari SurfaceFlinger (dengan fallback gfxinfo). Diperlukan izin DUMP sekali lewat ADB.",
        "FPS reads real frames from SurfaceFlinger (with gfxinfo fallback). Requires DUMP granted once via ADB.",
    )
    val copyCommand get() = t("Salin ADB", "Copy ADB")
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
}

val LocalStrings = staticCompositionLocalOf { Strings(Lang.ID) }
