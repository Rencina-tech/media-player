# Media Player (musik, video, foto)

Aplikasi Android (Kotlin + Jetpack Compose + Media3 ExoPlayer).

- **Musik**: daftar lagu dari HP, play/pause, next/prev, seekbar, kecepatan 0.25x sampai 6x.
- **Video**: diputar dengan frame rate asli. Pengaturan (tombol tune): kecepatan 0.25x sampai 6x (preset + slider, nada bisa dijaga), batas FPS (mis. 60 jadi 40), turunkan resolusi tampilan (1080p sampai 240p), dan penjernih tanpa AI (sharpen, kontras, warna) di GPU. Ketuk dua kali di kiri/kanan untuk mundur/maju 10 detik.
- **Info file**: tahan lama item di daftar, atau tombol info di pemutar (nama, lokasi, ukuran, durasi, resolusi, FPS, codec, bitrate, tanggal).
- **Foto**: dibuka dengan resolusi asli dan bisa di-zoom tanpa blur (SubsamplingScaleImageView). Ada filter kontras dan warna.

## Cara build

**Android Studio**: buka folder ini, tunggu sync, lalu Build > Build APK(s).

**Dari HP (GitHub Actions)**: upload folder ini ke repo GitHub, buka tab Actions > Build APK > Run workflow. APK ada di bagian Artifacts.

## Rilis

Workflow membuat APK **release** yang sudah ditandatangani (`app/release.keystore`, hanya untuk pemakaian pribadi). APK ada di Artifacts (`app-release`). Selama keystore tetap sama, APK baru bisa langsung menimpa versi lama.

Folder `gradlew`/wrapper tidak disertakan; workflow memakai Gradle 8.7 langsung.
