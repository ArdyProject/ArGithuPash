# ArGithuPash

Aplikasi Native Android (Kotlin + Jetpack Compose) untuk login sekali menggunakan **GitHub Classic Token**, menjelajahi daftar repository, melihat **struktur pohon direktori (file tree)**, memantau status **GitHub Actions Workflow**, dan melihat profil akun GitHub.

## Fitur di Versi Awal (v1.0)
- **One-Time Login (GitHub Classic Token):** Token disimpan secara terenkripsi menggunakan `EncryptedSharedPreferences`.
- **Daftar Repository:** Pencarian real-time, filter Public/Private, info branch utama, bahasa pemrograman, dan waktu update.
- **Pohon Direktori Interaktif (Directory Tree):** Menampilkan struktur folder dan file secara hierarkis dengan expand/collapse folder, ikon tipe file, ukuran file, serta pratinjau isi kode file.
- **Monitor Workflow:** Melihat riwayat build GitHub Actions pada setiap repository.
- **Tab About Akun GitHub:** Menampilkan profil akun GitHub yang terhubung, statistik repo, status token, dan opsi ganti token/logout.

## Cara Build APK Otomatis di GitHub
1. Buat repository baru di GitHub.
2. Upload seluruh isi folder project `ArGithuPash` ini ke repository tersebut.
3. GitHub Actions (`.github/workflows/build.yml`) akan otomatis berjalan dan menghasilkan file `app-debug.apk` di bagian **Artifacts**.
