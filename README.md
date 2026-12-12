# Media Player (musik, video, foto)

Aplikasi Android (Kotlin + Jetpack Compose + Media3 ExoPlayer).

- **Musik**: daftar lagu dari HP, play/pause, next/prev, seekbar.
- **Video**: diputar dengan frame rate asli (60fps atau lebih, selama HP mendukung). Ada penjernih tanpa AI (sharpen, kontras, warna) yang jalan di GPU, bisa dimatikan/diatur lewat tombol "Penjernih".
- **Foto**: dibuka dengan resolusi asli dan bisa di-zoom tanpa blur (SubsamplingScaleImageView). Ada filter kontras dan warna.

## Cara build

**Android Studio**: buka folder ini, tunggu sync, lalu Build > Build APK(s).

**Dari HP (GitHub Actions)**: upload folder ini ke repo GitHub, buka tab Actions > Build APK > Run workflow. APK ada di bagian Artifacts (`app-debug`).

Folder `gradlew`/wrapper tidak disertakan; workflow memakai Gradle 8.7 langsung.
