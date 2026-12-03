# ArGithuPash

Aplikasi Native Android (Kotlin + Jetpack Compose) untuk mengelola repository GitHub langsung dari HP:
- **One-Time Login (GitHub Classic Token):** Token disimpan secara terenkripsi menggunakan `EncryptedSharedPreferences`.
- **Daftar Repository:** Pencarian real-time, filter Public/Private, info branch utama, dan bahasa pemrograman.
- **Pohon Direktori Interaktif (Directory Tree):** Struktur folder & file hierarkis dengan expand/collapse folder serta pratinjau isi kode.
- **Select Folder & Multi-File Push:** Pilih folder lokal Android via Storage Access Framework (SAF), deteksi otomatis perubahan **Added / Modified / Deleted** menggunakan Git Blob SHA-1, lalu push semua perubahan dalam 1 commit via GitHub Git Data API.
- **Monitor Workflow APK & Log Error:** Lihat status build GitHub Actions, **download artifact APK** langsung lewat Android DownloadManager, dan filter baris error dari log workflow yang gagal.
- **Tab About Akun GitHub:** Informasi profil akun, statistik repo, status token, dan opsi ganti token/logout.

## Cara Build APK Otomatis di GitHub
1. Buat repository baru di GitHub.
2. Upload seluruh isi folder project `ArGithuPash` ini ke repository tersebut (termasuk folder `.github/workflows/build.yml`).
3. GitHub Actions akan otomatis berjalan dan menghasilkan file `app-debug.apk` di bagian **Artifacts**.
