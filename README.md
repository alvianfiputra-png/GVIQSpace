# GVIQ Space

Peluncur game (game launcher) ringan untuk Android, tampilan landscape, dibuat dengan Kotlin dan Jetpack Compose.

> Proyek tidak resmi dan tidak berafiliasi dengan vivo atau iQOO.

## Fitur
- Layar loading animasi (riak, logo, bar shimmer)
- Carousel game 3D: geser, lalu tekan untuk memulai game
- Latar gelombang dinamis yang mengikuti warna logo game (Palette API)
- Latar kartu dari logo game yang di-zoom
- Efek suara yang dibuat lewat kode (tanpa file audio) dan getar halus
- Mode hemat baterai: animasi latar berhenti

## Batasan (jujur)
Aplikasi biasa tidak bisa mengatur CPU/GPU, frame boost, atau touch sampling seperti Game Turbo bawaan, karena itu butuh izin sistem. GVIQ Space hanya berfungsi sebagai peluncur game dengan tampilan khusus.

## Tech stack
Kotlin, Jetpack Compose (Material 3), AndroidX Palette, SoundPool, GitHub Actions.

## Build
Push ke `main`, lalu ambil APK di tab **Actions → Artifacts**. Untuk rilis: `git tag v1.0.0 && git push origin v1.0.0`.

## Catatan
Game dikenali lewat kategori sistem (`CATEGORY_GAME`) atau daftar `KnownGames` di `GameRepository.kt`. Tambahkan package name game yang tidak muncul.

## Lisensi
MIT
