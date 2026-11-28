# MUSIK PREMIUM — Android Studio project

**Nama:** MUSIK PREMIUM  
**Developer credit:** K4RMA HANDSOME  
**UI:** Dark Premium  
**Package:** `com.k4rma.musikpremium`

## Yang sudah ada di prototype
- Native Android project (Java / Android SDK).
- Dark UI, halaman Home, Search, Library, Streak, Settings.
- Katalog online Jamendo dimuat otomatis saat Home dibuka dan pencarian online di halaman Search (menggunakan ID publik khusus testing; wajib ganti dengan client_id milik developer sebelum distribusi).
- Pilih file audio dari perangkat dan putar dengan MediaPlayer.
- Mini-player bar di dalam aplikasi.
- Membuat playlist untuk akun non-guest dan memilih beberapa lagu lokal untuk dimasukkan ke playlist (penyimpanan lokal).
- Guest dibatasi dari pembuatan playlist.
- Penghitung waktu dengar 10 menit/hari saat pemutar sedang berjalan.
- Tombol Chat Admin membuka `https://t.me/K4RMAREAL`.
- Kredit developer di halaman About.

## Yang belum aktif / perlu integrasi sebelum rilis
1. **Katalog otomatis & streaming online:** prototype mengakses Jamendo API untuk katalog dan streaming lagu yang tersedia. ID bawaan adalah ID publik untuk pengujian read API saja; daftar aplikasi Jamendo sendiri untuk memperoleh client_id milikmu. Periksa lisensi setiap lagu dan ketentuan penggunaan sebelum distribusi. Jamendo membatasi API gratis untuk penggunaan non-komersial; penggunaan komersial perlu lisensi/izin tersendiri. Spotify tidak menyediakan hak untuk memutar seluruh audio katalognya secara bebas di aplikasi pihak ketiga.
2. **Login email & Google:** UI awal tersedia, tetapi perlu membuat Firebase project untuk aplikasi Android, mengaktifkan Email/Password dan Google provider, lalu menambahkan `google-services.json` dan konfigurasi SDK.
3. **Public playlist lintas pengguna:** perlu backend/database + aturan keamanan dan akun terautentikasi. Prototype ini menyimpan playlist lokal saja; follow/like publik belum tersedia.
4. **Background playback & Android media notification:** perlu implementasi MediaSession/foreground media service.
5. **Dynamic Island-style bar:** saat ini berupa mini-player bar di dalam aplikasi; bukan Dynamic Island sistem iOS. Android dapat memakai media notification/lock-screen controls melalui MediaSession.
6. **APK build:** workflow GitHub Actions disertakan di `.github/workflows/android-build.yml`; jalankan workflow setelah mengunggah project ke repository GitHub untuk menghasilkan APK debug sebagai artifact.

## Cara membuka
1. Ekstrak ZIP.
2. Buka folder `MUSIK_PREMIUM_Android` melalui Android Studio.
3. Gunakan JDK 17 dan Android SDK 35.
4. Sync Gradle, lalu Run ke perangkat Android atau emulator.

Project ini adalah fondasi/prototype source code, bukan APK siap rilis. Build APK melalui Android Studio setelah Gradle sync berhasil.


## Mengaktifkan katalog Jamendo
Di `MainActivity.java`, ganti konstanta `JAMENDO_CLIENT_ID` dengan client ID milik aplikasi yang didaftarkan pada Jamendo Developer Portal. Nilai yang ada di source hanyalah ID publik untuk pengujian read API dan tidak boleh dipakai sebagai kredensial rilis. Penggunaan API gratis dibatasi untuk non-komersial dan setiap konten tunduk pada lisensi kreatornya.

## Batasan prototype saat ini
- Streaming online bergantung pada koneksi, ketersediaan stream, dan syarat lisensi tiap lagu.
- Playlist saat ini hanya lokal; belum bisa dibagikan, di-follow, atau di-like lintas akun.
- Login email/Google saat ini berupa UI informasi, bukan autentikasi aktif.
- Mini-player hanya tampil di dalam aplikasi; playback background/notification belum dibuat.
- Build APK belum dapat diverifikasi di lingkungan ini karena Android SDK/Gradle tidak tersedia.


## Launcher icon
Ikon anime neon ungu pilihan pengguna sudah dipasang sebagai launcher icon untuk density mdpi hingga xxxhdpi, termasuk adaptive icon Android 8+.


## Target kompatibilitas Android
- Minimum SDK: 24 (Android 7.0 Nougat).
- Target SDK: 34 (Android 14).
- Compile SDK: 35.
- Aplikasi dikonfigurasi agar dapat dipasang pada Android 7 sampai Android 14. Kompatibilitas akhir tetap perlu diuji pada perangkat/emulator di tiap versi Android.


## Integrasi dependency tahap lanjut
Firebase Auth, Firestore, dan AndroidX Media3 dependencies telah ditambahkan sebagai fondasi. Layanan tersebut belum aktif: Firebase memerlukan `google-services.json`, provider Auth, serta Firestore security rules. Media3 memerlukan implementasi service/session dan pengujian tambahan. Lihat `FIREBASE_SETUP_REQUIRED.md` dan `MEDIA_AND_RELEASE_CHECKLIST.md`.


## Status integrasi Firebase (pembaruan)
- `google-services.json` pengguna dipasang pada `app/google-services.json`.
- Google Services Gradle plugin diterapkan pada modul aplikasi.
- Firebase Authentication email/password: implementasi daftar, masuk, sesi tersimpan, dan keluar.
- Profil pengguna ditulis ke koleksi `users` menggunakan UID Firebase.
- Pembuatan playlist akun mengirim dokumen private awal ke koleksi `playlists`; daftar/isi playlist belum disinkronkan dan masih lokal.
- Google Sign-In belum diaktifkan di kode. Perlu SHA-1 aplikasi dan OAuth Web Client ID dari Firebase/Google Cloud.
- Like/follow publik lintas akun belum diimplementasikan.
- Security Rules harus cocok dengan field yang dipakai kode. Jangan memakai test-user sebagai UID akun sungguhan.
- APK belum dibangun atau diuji; proyek harus di-build di lingkungan Android SDK/Gradle.
