# GVIQ Space

Peluncur game (game launcher) ringan untuk Android, tampilan landscape **full-screen imersif**, dibuat dengan Kotlin dan Jetpack Compose.

> Proyek tidak resmi dan tidak berafiliasi dengan vivo atau iQOO.

## Fitur
- **Full-screen imersif** di perangkat mobile (status bar & navigation bar disembunyikan otomatis, menghormati kamera punch-hole/display cutout)
- Layar loading animasi modern, carousel game 3D dengan efek glow fokus, badge durasi bermain, dan latar logo blur parallax
- Latar gelombang dinamis yang mengikuti warna game dan ikut bergeser saat carousel digeser
- Efek suara kustom (`res/raw`) dan getar halus
- **Header live stats** (GPU % / MHz, suhu dengan sumber aktual `GPU`/`CPU`/`SOC`/`BAT`, RAM tersedia, refresh rate layar `Hz`)
- **Daftar game otomatis diperbarui** saat app dibuka dan saat ada instal/hapus aplikasi
- **Tambah atau sembunyikan game manual** (tekan lama kartu, tombol `+` di beranda, atau Pengaturan › Kelola game)
- **Statistik durasi bermain** (7 hari / semua), dengan grafik harian animasi & peringkat game
- **Shortcut di ikon app**: 3 game dengan durasi bermain terbanyak
- **Overlay performa** (suhu, FPS, GPU, baterai, RAM, jam) hanya saat game dibuka dari GVIQ Space.
  Mendukung **pratinjau langsung** di Pengaturan, pewarnaan status dinamis, pemisah rapi, posisi default tengah atas, geser & tempel otomatis (halus), serta tombol ciutkan
- **Diagnostik sensor & FPS** di Pengaturan: menampilkan refresh rate layar, status sensor GPU, sumber suhu, beban CPU, RAM, serta status izin `DUMP`
- **Controller** kabel/nirkabel: indikator terhubung, panduan kontrol di beranda, navigasi D-pad/stik, A untuk mulai, B kembali, Start pengaturan

## Izin yang dipakai dan alasannya
| Izin | Dipakai untuk |
|---|---|
| Tampil di atas aplikasi lain | Overlay performa |
| Akses penggunaan | Mendeteksi game yang sedang di layar: overlay hanya saat game aktif, durasi akurat |
| Notifikasi | Notifikasi sesi game (foreground service) |
| DUMP (opsional, lewat ADB) | FPS game lain secara akurat (`SurfaceFlinger` + fallback `gfxinfo`) |

## Akurasi FPS & Sensor (jujur)
- **FPS** menggunakan `dumpsys SurfaceFlinger --latency` dengan pemilihan layer `SurfaceView (BLAST)` cerdas (mengabaikan `Background`/`Bounds`/`Splash`), perhitungan **delta frame timestamp** (akurat di 30/60/90/120/144/165+ FPS tanpa mentok buffer 127 frame dan menampilkan `0` saat game benar-benar diam/pause), serta fallback ke `dumpsys gfxinfo <pkg> framestats`. Tetap butuh izin `DUMP` sekali lewat ADB.
- **GPU** mendukung jalur Qualcomm Adreno (`gpu_busy_percentage`, `gpubusy` delta 64-bit), MediaTek GED, ARM Mali, Exynos, PowerVR, serta devfreq dinamis. Bila utilisasi diblokir OS tetapi frekuensi (`cur_freq`/`gpuclk`) terbaca, ditampilkan dalam satuan `MHz` secara jujur (tidak dipalsukan menjadi `%`).
- **Suhu** memilih pembacaan puncak dari zona thermal valid (`GPU` > `CPU` > `SOC`), mendukung format miliderajat & sepersepuluh derajat, dan fallback ke suhu baterai (`BAT`).
- **CPU** memakai delta `/proc/stat` hanya jika diizinkan kernel; bila diblokir SELinux, tampil "—".

## Tech stack
Kotlin, Jetpack Compose (Material 3), AndroidX Palette, SoundPool, UsageStatsManager, foreground service + overlay (WindowManager), InputManager, ShortcutManager, GitHub Actions.

## Build
Push ke `main`, lalu ambil APK di tab **Actions → Artifacts**. Untuk rilis: `git tag v2.1.0 && git push origin v2.1.0`.

## Lisensi
MIT
