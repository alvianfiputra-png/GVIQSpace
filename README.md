# GVIQ Space

Peluncur game (game launcher) ringan untuk Android, tampilan landscape **full-screen imersif**, dibuat dengan Kotlin dan Jetpack Compose.

> Proyek tidak resmi dan tidak berafiliasi dengan vivo atau iQOO.

## Fitur Utama (v3.0.0)
- **Hero Backdrop Dinamis & Transisi Launch Sinematik**: latar blur game aktif ikut *crossfade* lembut di belakang gelombang, dan kartu game membesar halus saat tombol `MULAI` ditekan.
- **Full-screen imersif** di perangkat mobile (status bar & navigation bar otomatis tersembunyi, mendukung kamera punch-hole/display cutout).
- **Onboarding Interaktif**: panduan izin langkah demi langkah dengan ceklis status *live*.
- **Optimalisasi Performa & Baterai**:
  - **Disk cache** untuk backdrop blur (`cacheDir`) agar pembukaan aplikasi jauh lebih cepat.
  - `WaveBackground` teroptimasi (alokasi `Brush` di-cache, `STEP` adaptif density, otomatis diam saat mode hemat daya).
  - **Auto-pause saat layar mati** (`ACTION_SCREEN_OFF` / `ON`) pada `GameSessionService` supaya durasi & polling tidak terbuang saat HP terkunci.
- **Overlay performa & Mini Panel Cepat**:
  - Pill kustom (SUHU, FPS, GPU, BAT, RAM, JAM) dengan pengaturan ukuran, transparansi, interval pembaruan, dan peringatan suhu panas.
  - Ketuk ikon ciut untuk membuka **Mini Panel Cepat** (timer sesi `MM:SS`, tombol `HUD`, dan `HOME` kembali ke GVIQ Space).
- **Pengaturan 2 Panel Bergaya Konsol**: 6 kategori (*Umum*, *Overlay*, *Tampilan*, *Audio*, *Controller*, *Izin & Sensor*), pratinjau overlay langsung, dan diagnostik sensor real-time.
- **Backup & Restore JSON (SAF)**: ekspor/impor pengaturan, daftar game manual, dan riwayat statistik tanpa izin penyimpanan khusus.
- **SFX Stereo 48 kHz** terpisah untuk *loading*, *klik*, *geser*, dan *masuk game* + slider volume & tombol uji suara.
- **Statistik Permainan Simpel**: filter `7 hari / Semua`, ringkasan total + grafik mingguan minimalis, serta info `avg FPS` dan suhu puncak per game bila tersedia.
- **Controller** kabel/nirkabel dengan indikator baterai dan panduan pemetaan tombol.

## Izin yang dipakai
| Izin | Dipakai untuk |
|---|---|
| Tampil di atas aplikasi lain | Overlay performa & mini panel cepat |
| Akses penggunaan | Deteksi game aktif dan durasi akurat |
| Notifikasi | Notifikasi sesi game (foreground service) |
| DUMP (opsional, lewat ADB) | FPS game lain secara akurat (`SurfaceFlinger` + fallback `gfxinfo`) |

## Build
Push ke `main`, lalu ambil APK di tab **Actions → Artifacts**. Untuk rilis: `git tag v3.0.0 && git push origin v3.0.0`.

## Lisensi
MIT
