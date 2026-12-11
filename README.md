# 📱 NugasYuk! — Aplikasi Produktivitas Mahasiswa

**NugasYuk!** adalah aplikasi mobile berbasis Android (*offline-first*) yang dirancang untuk membantu mahasiswa mengelola jadwal kuliah, tugas, catatan materi, serta sesi belajar fokus (Pomodoro) secara terintegrasi dalam satu platform modern.

---

## 📥 Download Aplikasi (Android)

Unduh file instalasi resmi (**v1.0.0**) langsung melalui halaman GitHub Releases untuk dipasang di perangkat Android (minimal Android 7.0 / API 24):

[![Download APK](https://img.shields.io/badge/Download-NugasYuk%20v1.0.0%20(.apk)-2ea44f?style=for-the-badge&logo=android)](https://github.com/Jhamax/NugasYuk-Android/releases/download/v1.0.0/NugasYuk.apk)

> **Catatan Instalasi:** Jika muncul peringatan dari Google Play Protect saat memasang file `.apk` di luar Play Store, pilih **Tetap install** (*Install anyway*).

---

## ✨ Fitur Utama

- **Autentikasi Lokal (Offline-First):** Registrasi dan Login menggunakan Email atau NIM yang tersimpan aman di perangkat.
- **Beranda (Dashboard):** Aksi cepat (*Quick Action*), *Mini Calendar* mingguan, pelacak *streak* belajar harian, progres kelas, dan pengingat *deadline* mendesak.
- **Kelasku (Manajemen Mata Kuliah):** Pencarian dan filter kelas berdasarkan semester maupun label warna, manajemen daftar tugas dengan tingkat prioritas (*High/Medium/Low*), serta catatan materi per mata kuliah.
- **Fokus (Pomodoro Timer):** Pengatur waktu konsentrasi (25 menit fokus & 5 menit istirahat) dilengkapi fitur **Catatan Cepat** untuk mencatat ide di tengah sesi belajar.
- **Riwayat & Statistik:** Rekap riwayat penyelesaian tugas beserta grafik performa produktivitas.
- **Profil & Pengaturan:** Kustomisasi profil & foto beranda, dukungan *Mode Gelap/Terang*, serta pengaturan notifikasi pengingat tugas dan jadwal kelas.

---

## 📸 Tampilan Aplikasi

| Beranda (Dashboard) | Kelasku | Fokus (Pomodoro) | Riwayat & Statistik | Profil & Pengaturan |
| :---: | :---: | :---: | :---: | :---: |
| <img src="screenshots/beranda.jpeg" width="160"/> | <img src="screenshots/kelasku.jpeg" width="160"/> | <img src="screenshots/fokus.jpeg" width="160"/> | <img src="screenshots/riwayat.jpeg" width="160"/> | <img src="screenshots/profile.jpeg" width="160"/> |

---

## 🛠️ Tech Stack & Arsitektur

Aplikasi ini dibangun menggunakan standar *Modern Android Development*:

- **Bahasa:** Kotlin
- **Build System:** Gradle (Kotlin DSL `.kts`)
- **UI Toolkit:** Jetpack Compose (Material 3)
- **Arsitektur:** MVVM + Clean Architecture
- **Database Lokal:** Room Database
- **Penyimpanan Sesi & Preferensi:** Jetpack DataStore
- **Dependency Injection:** Dagger Hilt
- **Asynchronous:** Kotlin Coroutines & Flow
- **Navigasi:** Jetpack Navigation Compose
- **Background Task & Notifikasi:** WorkManager & AlarmManager
- **Visualisasi Grafik:** Vico Chart

---

## 📂 Struktur Proyek

```text
app.project.nugaskuy/
├── data/
│   ├── local/
│   │   ├── dao/          # Query database (UserDao, KelasDao, TugasDao, CatatanDao)
│   │   ├── entity/       # Tabel entitas Room Database
│   │   └── AppDatabase.kt
│   ├── preferences/      # DataStore untuk sesi login & pengaturan tema/notifikasi
│   └── repository/       # Implementasi sumber data
├── domain/
│   ├── model/            # Model data bersih untuk UI
│   └── repository/       # Interface repository
├── di/                   # Modul Dagger Hilt
├── ui/
│   ├── components/       # Komponen UI reusable
│   ├── theme/            # Konfigurasi warna, tipografi, dan tema (Light/Dark)
│   ├── navigation/       # Rute navigasi dan Bottom Navigation Bar
│   └── screens/          # Layar & ViewModel per fitur (auth, beranda, kelasku, fokus, riwayat, profil)
├── worker/               # Background service untuk Pomodoro & pengingat jadwal
└── MainActivity.kt
```

---

## 🚀 Cara Menjalankan Proyek (Setup Lokal)

1. Pastikan sudah menginstal **Android Studio** versi terbaru (Ladybug atau lebih baru) beserta **JDK 17**.
2. Clone repository ini:
   ```bash
   https://github.com/Jhamax/NugasYuk-Android.git
   ```
3. Buka folder proyek di Android Studio.
4. Tunggu hingga proses **Gradle Sync** selesai mengunduh seluruh *dependencies*.
5. Jalankan aplikasi menggunakan Emulator atau perangkat Android fisik (minimal Android 7.0 / API 24).

---

## 🤝 Aturan Kerja Tim (Git Workflow)

Agar kolaborasi berjalan lancar tanpa konflik kode:

1. **Branch Utama:**
   * `main`: Kode stabil siap rilis (Production).
   * `dev`: Branch integrasi utama selama masa pengembangan.
2. **Alur Pengerjaan Fitur:**
   * Selalu tarik pembaruan terbaru dari `dev` sebelum mulai bekerja:
     ```bash
     git checkout dev
     git pull origin dev
     ```
   * Buat *branch* baru dari `dev` sesuai fitur yang dikerjakan:
     * `dev-faishal`
     * `dev-rifki`
     * `dev-naufald`
     * `dev-rahman`
   * Gunakan format pesan *commit* yang jelas (`feat:`, `fix:`, `ui:`, `chore:`):
     ```bash
     git commit -m "feat: menambahkan halaman registrasi dan validasi NIM"
     ```
   * Lakukan *Push* ke branch fitur Anda, lalu buat **Pull Request (PR)** ke branch `dev` untuk direview bersama.

---

## 👥 Tim Pengembang

Dikembangkan oleh **Kelompok 3 — Teknik Informatika UIN Sunan Gunung Djati Bandung**.
