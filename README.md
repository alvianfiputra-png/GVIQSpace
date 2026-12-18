# GVIQ Space

Peluncur game (game launcher) ringan untuk Android, tampilan landscape, dibuat dengan Kotlin dan Jetpack Compose.

> Proyek tidak resmi dan tidak berafiliasi dengan vivo atau iQOO.

## Fitur
- Layar loading animasi, carousel game 3D dengan latar logo yang di-blur lembut
- Latar gelombang dinamis yang mengikuti warna game dan ikut bergeser saat carousel digeser
- Efek suara kustom (`res/raw`) dan getar halus
- **Daftar game otomatis diperbarui** saat app dibuka dan saat ada instal/hapus aplikasi
- **Tambah atau sembunyikan game manual** (tekan lama kartu, atau Pengaturan › Kelola game)
- **Statistik durasi bermain** (7 hari / semua), dengan grafik harian
- **DND otomatis** saat GVIQ Space terbuka dan selama game berjalan, lalu dikembalikan
- **Shortcut di ikon app**: 3 game dengan durasi bermain terbanyak
- **Overlay performa** (suhu, FPS, GPU, baterai, RAM, jam) hanya saat game dibuka dari GVIQ Space.
  Posisi default tengah atas, bisa digeser lalu otomatis menempel ke atas atau bawah, bisa disembunyikan
- **Pengaturan** (pojok kiri bawah): Bahasa Indonesia/English, isi overlay, DND, tampilan, suara, controller, izin
- **Controller** kabel/nirkabel: indikator terhubung, navigasi D-pad/stik, A untuk mulai, B kembali, Start pengaturan

## Izin yang dipakai dan alasannya
| Izin | Dipakai untuk |
|---|---|
| Tampil di atas aplikasi lain | Overlay performa |
| Akses penggunaan | Mendeteksi game yang sedang di layar: overlay hanya saat game aktif, durasi akurat |
| Akses Jangan Ganggu | DND otomatis |
| Notifikasi | Notifikasi sesi game (foreground service) |
| DUMP (opsional, lewat ADB) | FPS game lain |

## Batasan (jujur)
- Aplikasi biasa tidak bisa mengatur CPU/GPU, frame boost, atau touch sampling seperti Game Turbo bawaan.
- **FPS** game lain tidak tersedia lewat API resmi. Hanya terbaca jika izin `DUMP` diberikan sekali lewat ADB, dan itu pun tergantung perangkat. Jika tidak, tampil "—".
- **GPU** dibaca dari file sensor yang umum, tetapi banyak HP memblokirnya, jadi bisa tampil "—". Suhu otomatis memakai suhu baterai jika sensor CPU/GPU tidak terbaca.
- **Memutus controller Bluetooth** tidak bisa dilakukan aplikasi biasa. Tombol "Putuskan" membuka pengaturan Bluetooth, atau controller bisa diabaikan di dalam GVIQ Space.
- Tanpa izin Akses penggunaan, durasi dihitung dari game dibuka sampai pengguna kembali ke GVIQ Space (kurang akurat), dan overlay tidak aktif.

## Tech stack
Kotlin, Jetpack Compose (Material 3), AndroidX Palette, SoundPool, UsageStatsManager, foreground service + overlay (WindowManager), InputManager, ShortcutManager, GitHub Actions.

## Build
Push ke `main`, lalu ambil APK di tab **Actions → Artifacts**. Untuk rilis: `git tag v2.0.0 && git push origin v2.0.0`.

Catatan: APK ditandatangani dengan kunci debug yang dibuat ulang di setiap build, jadi uninstall versi lama sebelum memasang yang baru.

## Catatan
Game dikenali lewat kategori sistem (`CATEGORY_GAME`) atau daftar `KnownGames` di `GameRepository.kt`. Game yang tidak muncul bisa ditambahkan lewat Pengaturan › Kelola game.

## Lisensi
MIT
