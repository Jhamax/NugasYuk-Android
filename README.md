# <img src="screenshots/nugasyuk.png" width="32" align="absmiddle"/>&nbsp; NugasYuk! — Aplikasi Produktivitas Mahasiswa

**NugasYuk!** adalah aplikasi mobile berbasis Android (*offline-first*) yang dirancang untuk membantu mahasiswa mengelola jadwal kuliah, tugas, agenda ujian & rutinan, catatan materi, serta sesi belajar fokus (Pomodoro) secara terintegrasi dalam satu platform modern.

[![Version](https://img.shields.io/badge/Version-v1.1.0-1f6feb?style=for-the-badge)](https://github.com/Jhamax/NugasYuk-Android/releases/tag/v1.1.0)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024)-3ddc84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Jhamax/NugasYuk-Android)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7f52ff?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Offline-First](https://img.shields.io/badge/Storage-Offline--First%20(Room)-orange?style=for-the-badge)](https://developer.android.com/training/data-storage/room)

---

## 📥 Download Aplikasi (Android)

Unduh file instalasi resmi langsung melalui halaman **GitHub Releases** untuk dipasang di perangkat Android (minimal **Android 7.0 / API 24**):

| Versi | Keterangan | Tautan Download |
| :--- | :--- | :--- |
| **v1.1.0 (Terbaru)** | Penyegaran Dashboard, Agenda & Rutinan, Kalender & Jadwal Hari Ini, Asisten NugasYuk!, Lampiran Penugasan (PDF, Google Drive, Gambar), Ekspor PDF, Tips Produktivitas, Pelaporan Bug, & Migrasi Room v11 | [![Download v1.1.0](https://img.shields.io/badge/Download-v1.1.0%20(.apk)-2ea44f?style=flat-square&logo=android)](https://github.com/Jhamax/NugasYuk-Android/releases/download/v1.1.0/NugasYuk.apk) |
| **v1.0.0 (Rilis Awal)** | Versi rilis perdana (dalam proses peninjauan di Google Play Store) | [![Download v1.0.0](https://img.shields.io/badge/Download-v1.0.0%20(.apk)-6e7681?style=flat-square&logo=android)](https://github.com/Jhamax/NugasYuk-Android/releases/download/v1.0.0/NugasYuk.apk) |

> **Catatan Instalasi:** Jika muncul peringatan dari Google Play Protect saat memasang file `.apk` di luar Play Store, pilih **Tetap install** (*Install anyway*).
>
> *Status Google Play Store: Sedang dalam proses peninjauan (v1.0.0).*

---

## 📜 Riwayat Versi (Changelog)

### 🆕 v1.1.0 — Pembaruan Fitur, UI & Stabilitas Database
- **Penyegaran Dashboard (Beranda):** Tampilan beranda diperbarui agar lebih rapi, informatif, dan nyaman digunakan.
- **Agenda & Rutinan:** Pencatatan agenda dengan kategori (`UH`, `UTS`, `UAS`, `PRIBADI`) serta fitur **Rutinan** berulang sesuai hari pilihan.
- **Kalender & Jadwal Hari Ini:** Penambahan tampilan kalender dan ringkasan jadwal kegiatan/kelas hari ini agar aktivitas harian lebih mudah dipantau.
- **Asisten NugasYuk!:** Asisten interaktif dalam aplikasi untuk mengecek aktivitas hari ini, mengelola agenda, membuka kalender, dan mencari catatan dengan cepat.
- **Lampiran Tugas Lengkap:** Penambahan fitur *insert* dokumen **PDF**, tautan **Google Drive**, dan **gambar** untuk setiap penugasan.
- **Ekspor PDF:** Kemudahan mengekspor catatan materi kuliah menjadi file PDF siap bagikan.
- **Tips Produktivitas:** Halaman kumpulan tips belajar dan manajemen waktu langsung di dalam aplikasi.
- **Pelaporan Bug:** Fitur lapor masalah/bug atau saran langsung ke **GitHub Issues** maupun **Email** pengembang dengan informasi versi aplikasi dan perangkat yang otomatis terisi.
- **Manajemen Versi Dinamis & Migrasi Room v11:** Penggunaan `BuildConfig.VERSION_NAME` serta migrasi Room Database terstruktur (**v11**) agar data pengguna v1.0.0 tetap aman saat memperbarui ke v1.1.0.

### 📦 v1.0.0 — Rilis Perdana (*Initial Release*)
- **Autentikasi Lokal (*Offline-First*):** Registrasi dan Login menggunakan Email atau NIM yang tersimpan secara lokal di perangkat.
- **Beranda (Dashboard):** Aksi cepat (*Quick Action*), *Mini Calendar* mingguan, pelacak *streak* belajar harian, progres kelas, dan pengingat *deadline* mendesak.
- **Kelasku:** Manajemen mata kuliah dengan pencarian, filter semester/label warna, daftar tugas dengan prioritas (*High/Medium/Low*), serta catatan materi per mata kuliah.
- **Fokus (Pomodoro Timer):** Pengatur waktu konsentrasi (25 menit fokus & 5 menit istirahat) dilengkapi fitur **Catatan Cepat**.
- **Riwayat & Statistik:** Rekap riwayat penyelesaian tugas beserta grafik performa produktivitas.
- **Profil & Pengaturan:** Kustomisasi profil & foto, dukungan *Mode Gelap/Terang*, serta pengaturan notifikasi pengingat tugas dan jadwal kelas.

---

## ✨ Fitur Utama

- **Autentikasi Lokal & Mode Tamu (*Offline-First*):** Registrasi dan Login menggunakan Email atau NIM yang tersimpan aman secara lokal, dilengkapi opsi **Mode Tamu** untuk mencoba aplikasi langsung.
- **Beranda (Dashboard):** Tampilan terbaru dengan aksi cepat (*Quick Action*), kalender & jadwal hari ini, pelacak *streak* belajar harian, progres kelas, dan pengingat *deadline* mendesak.
- **Kelasku (Manajemen Mata Kuliah & Tugas):** Filter kelas berdasarkan semester dan label warna, detail ruangan & jadwal kuliah, manajemen tugas dengan prioritas (*High/Medium/Low*), lampiran **PDF, Google Drive, & gambar**, serta catatan materi dengan ekspor PDF.
- **Agenda & Rutinan:** Kelola jadwal ujian (`UH`, `UTS`, `UAS`), agenda pribadi, dan kegiatan rutin mingguan.
- **Fokus (Pomodoro Timer):** Pengatur waktu konsentrasi (25 menit fokus & 5 menit istirahat) dilengkapi fitur **Catatan Cepat** di tengah sesi belajar.
- **Riwayat & Statistik:** Rekap riwayat penyelesaian tugas beserta grafik performa produktivitas.
- **Asisten NugasYuk!:** Antarmuka percakapan cepat untuk membantu navigasi dan pengecekan aktivitas harian.
- **Profil, Tips & Pengaturan:** Kustomisasi profil & foto, dukungan *Mode Gelap/Terang*, **Tips Produktivitas**, pengaturan notifikasi tugas/Pomodoro, fitur **Pelaporan Bug** (GitHub Issues & Email), serta opsi **Hapus Akun Permanen / Reset Data Tamu**.

---

## 📸 Tampilan Aplikasi

| Beranda (Dashboard) | Asisten NugasYuk! | Kelasku | Penambahan Tugas & Catatan |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/beranda.jpeg" width="180"/> | <img src="screenshots/asisten.jpeg" width="180"/> | <img src="screenshots/kelasku.jpeg" width="180"/> | <img src="screenshots/tugas.jpeg" width="180"/> |

| Fokus (Pomodoro) | Riwayat & Statistik | Profil & Pengaturan |
| :---: | :---: | :---: |
| <img src="screenshots/fokus.jpeg" width="180"/> | <img src="screenshots/riwayat.jpeg" width="180"/> | <img src="screenshots/profile.jpeg" width="180"/> |

---

## 🛠️ Tech Stack & Arsitektur

Aplikasi ini dibangun menggunakan standar *Modern Android Development*:

- **Bahasa:** Kotlin
- **Build System:** Gradle (Kotlin DSL `.kts`)
- **UI Toolkit:** Jetpack Compose (Material 3)
- **Arsitektur:** MVVM + Clean Architecture
- **Database Lokal:** Room Database (v11 dengan *Database Migration*)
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
│   │   ├── dao/          # Query database (UserDao, ProduktifDao)
│   │   ├── entity/       # Tabel entitas Room (User, Kelas, Tugas, Catatan, FocusSession, Notifikasi, Agenda)
│   │   └── AppDatabase.kt
│   ├── preferences/      # DataStore untuk sesi login & pengaturan tema/notifikasi
│   └── repository/       # Implementasi sumber data
├── di/                   # Modul Dagger Hilt & migrasi Room (DatabaseModule.kt)
├── domain/
│   ├── model/            # Model data bersih untuk UI
│   └── repository/       # Interface repository
├── notification/         # Receiver & helper notifikasi (Agenda, Kelas, Tugas)
├── ui/
│   ├── asisten/          # Layar & ViewModel Asisten NugasYuk!
│   ├── components/       # Komponen UI reusable (CoachMark, NotePdfExporter, dll.)
│   ├── navigation/       # Rute navigasi & Bottom Navigation Bar
│   ├── screens/          # Layar & ViewModel per fitur (auth, beranda, kelasku, fokus, riwayat, profil)
│   └── theme/            # Konfigurasi warna, tipografi, dan tema (Light/Dark)
└── MainActivity.kt
```

---

## 🚀 Cara Menjalankan Proyek (Setup Lokal)

1. Pastikan sudah menginstal **Android Studio** versi terbaru (Ladybug atau lebih baru) beserta **JDK 17**.
2. Clone repository ini:
   ```bash
   git clone [https://github.com/Jhamax/NugasYuk-Android.git](https://github.com/Jhamax/NugasYuk-Android.git)
   ```
3. Buka folder proyek di Android Studio.
4. Tunggu hingga proses **Gradle Sync** selesai mengunduh seluruh *dependencies*.
5. Lakukan **Build → Make Project** (`Ctrl + F9`) agar `BuildConfig` otomatis ter-generate.
6. Jalankan aplikasi menggunakan Emulator atau perangkat Android fisik (minimal **Android 7.0 / API 24**).

---

## 🤝 Aturan Kerja Tim (Git Workflow)

Agar kolaborasi berjalan lancar tanpa konflik kode:

1. **Branch Utama:**
   - `main`: Kode stabil siap rilis (*Production*).
   - `dev`: Branch integrasi utama selama masa pengembangan.
2. **Alur Pengerjaan Fitur:**
   - Selalu tarik pembaruan terbaru dari `dev` sebelum mulai bekerja:
     ```bash
     git checkout dev
     git pull origin dev
     ```
   - Buat atau gunakan *branch* fitur sesuai pengembang:
     - `dev-faishal`
     - `dev-rifki`
     - `dev-naufald`
     - `dev-rahman`
   - Gunakan format pesan *commit* yang jelas (`feat:`, `fix:`, `ui:`, `chore:`):
     ```bash
     git commit -m "feat: menambahkan fitur agenda rutinan dan perbaikan migrasi database"
     ```
   - Lakukan `push` ke branch masing-masing, lalu buat **Pull Request (PR)** ke branch `dev` untuk direview bersama.

---

## 🔐 Kebijakan Privasi & Dukungan

- **Kebijakan Privasi:** [naufaldzaki28.github.io/nugasyuk-privacy](https://naufaldzaki28.github.io/nugasyuk-privacy/)
- **Laporkan Bug / Saran:** [GitHub Issues](https://github.com/Jhamax/NugasYuk-Android/issues/new) atau email ke `nugasyuksupport@gmail.com`

---

## 👥 Tim Pengembang

Dikembangkan oleh **Kelompok 3 — Teknik Informatika, Universitas Islam Negeri Sunan Gunung Djati Bandung**.
