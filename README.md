# Kostelle
### IF570L — Lab Mobile Application Programming
**Ujian Tengah Semester (UTS) & Ujian Akhir Semester (UAS) - Semester Ganjil 2026/2027**  
Universitas Multimedia Nusantara

---

## Overview

Kostelle merupakan konsep aplikasi Android yang menggabungkan marketplace kos dengan fitur manajemen sewa. Aplikasi ini membantu calon penyewa menemukan kos berdasarkan budget, lokasi, dan fasilitas yang diinginkan, sekaligus menampilkan rincian biaya sewa seperti sewa kamar, listrik, air, dan laundry dalam satu tempat.

Pada tahap UTS, aplikasi dibangun dengan Kotlin dan Jetpack Compose menggunakan Material 3, arsitektur MVVM, dan dummy data sebagai fondasi prototipe UI. Pada tahap **UAS**, prototipe tersebut dikembangkan menjadi aplikasi Android **offline-first** yang bekerja penuh end-to-end dengan dua peran pengguna (**Pencari Kos / Tenant** dan **Pemilik Kos / Owner**), **Room (SQLite)** sebagai *single source of truth*, **Jetpack DataStore** untuk persistensi sesi, **Supabase** (Auth, PostgREST, Storage, RPC) sebagai database online, **WorkManager + ConnectivityManager** untuk sinkronisasi otomatis, serta fitur native perangkat (**GPS + OSMDroid Maps**, **Kamera**, **Document/Media Picker**, dan **System Notifications**).

---

## Features

### Fitur Utama (Dari UTS & Disempurnakan End-to-End)
- **Pencarian kos** - Jelajahi dan cari kos berdasarkan nama, alamat, atau tipe kamar, lengkap dengan filter budget, fasilitas, favorit, dan jarak terdekat berbasis GPS.
- **Detail kos** - Lihat foto, rincian biaya, fasilitas, ketersediaan kamar real-time yang sinkron dengan unit kamar pemilik, dan peta lokasi interaktif **OSMDroid**.
- **Pengajuan sewa** - Kirim pengajuan sewa melalui form dengan validasi real-time, aturan blokir pengajuan ganda saat masih berstatus `Pending`, serta lampiran KTP via **File/PDF Picker** atau **Kamera langsung**.
- **Pembayaran BCA VA & QRIS** - Mendukung pembayaran via BCA Virtual Account (copy kode VA) dan QRIS, lengkap dengan unggah bukti transfer ke Supabase Storage.
- **Notifikasi & tagihan** - Lihat notifikasi tagihan bulanan, filter tagihan, status pembayaran (`Belum dibayar`, `Menunggu Verifikasi`, `Lunas`, `Dibatalkan`), serta notifikasi lokal sistem.
- **Antarmuka konsisten** - Tema Material 3 custom dengan nuansa coklat earthy (`EarthyBrown`) dan aksen hijau (`MutedGreen`), dilengkapi gesture *pull-to-refresh* dan indikator status sinkronisasi.

### Pengembangan Lanjutan UAS (Pencari Kos, Pemilik Kos, Native & Sync)
- **Autentikasi & Guest Mode** — Registrasi, login berbasis peran (Pencari Kos / Pemilik Kos), reset kata sandi langsung (`reset_password_direct` RPC), persistensi sesi offline dengan **DataStore**, serta mode *Guest*.
- **Kos Saya & Pembatalan Mandiri** — Pencari kos dapat melihat kos yang sedang ditempati, riwayat pengajuan, dan membatalkan pengajuan yang masih berstatus `Pending`.
- **Portal Pemilik Kos (Owner)** —
  - *Dashboard Pemilik*: Ringkasan properti, okupansi kamar, cashflow, pratinjau lampiran KTP, serta aksi **Setujui (ACC)** / **Tolak** pengajuan.
  - *Kelola Properti & Kamar (Full CRUD)*: Tambah/ubah/hapus kos, atur status hunian per unit kamar (pengosongan kamar otomatis membatalkan status sewa & tagihan aktif penyewa terkait).
  - *Tagihan Penghuni*: Buat tagihan baru, pratinjau bukti bayar, dan konfirmasi pembayaran **Lunas** secara manual.
- **Offline-First & Automatic Background Sync** — Seluruh CRUD bekerja saat offline melalui antrean `SyncStatus` di Room, lalu otomatis tersinkron ke Supabase lewat `NetworkMonitor` + `SyncWorker` (**WorkManager**) saat koneksi internet kembali.
- **Integrasi Fitur Native Nyata** — **GPS (`FusedLocationProviderClient`) + OSMDroid**, **Kamera (`TakePicture` + `FileProvider`)**, **Document/Media Picker (`OpenDocument`, `PickVisualMedia`)**, dan **System Notifications (`NotificationCompat`)** dengan penanganan runtime permission lengkap.

---

## Group Members

1. `[Abthal Akbar]` - `[00000121788]`
2. `[Ceryne]` - `[00000135652]`
3. `[Francent Jienarta]` - `[00000115728]`
4. `[Josiah Maximus Suryadi]` - `[00000108749]`

---

## Team Workflow

Proyek diorganisir dalam beberapa tahap pengembangan, dengan tanggung jawab dibagi berdasarkan area fitur. Tim menyusun struktur proyek, design system, dan alur navigasi bersama sebelum implementasi.

1. Perencanaan dan konvensi proyek didokumentasikan di `PLAN.md` serta disesuaikan dengan kriteria evaluasi di `RUBRIC.md`.
2. Setiap anggota mengerjakan fitur yang ditugaskan di branch Git masing-masing.
3. Pekerjaan yang selesai di-merge ke branch utama setelah review.
4. Tim berkoordinasi melalui WhatsApp dan diskusi tatap muka.
5. Aplikasi terintegrasi direview, diaudit terhadap rubrik UAS, dan diuji bersama (termasuk skenario offline → online sync dan unit test) sebelum dikumpulkan.

---

## Individual Contributions

### Anggota Team - `[Ceryne]` (`[00000135652]`)

**Tema Material 3, Pencarian Kos, Autentikasi & Portal Pemilik Kos**

- Menyiapkan struktur proyek dan tema Material 3 custom (`Color.kt`, `Type.kt`, `Shape.kt`, dan `Theme.kt`).
- Mengembangkan `SearchScreen`, `SearchViewModel`, `KosCard`, dan `KostellaBottomBar`.
- Mengembangkan **Portal Pemilik Kos & Alur Sewa Lanjutan**: `OwnerDashboardScreen`, `ManageRoomsScreen`, `OwnerBillingScreen`, `OwnerAccountScreen`, `RentalStatusScreen`, `AccountScreen`, `LandingScreen`, `LoginScreen`, dan `RegisterScreen`.

### Anggota Team - `[Francent Jienarta]` (`[00000115728]`)

**Navigasi, Detail Kos & Integrasi Fitur Native Nyata**

- Mengimplementasikan `NavGraph` dan `ScreenRoutes` untuk seluruh alur Pencari Kos dan Pemilik Kos.
- Mengembangkan `DetailScreen` dan `DetailViewModel` menggunakan `SavedStateHandle` untuk mengirim `kosId` yang dipilih, rincian biaya, serta ketersediaan kamar real-time.
- Mengimplementasikan **Integrasi Fitur Native Nyata**: `LocationHelper` (`FusedLocationProviderClient`) + `KosMapView` (`OSMDroid`), `rememberCameraCaptureLauncher` (`TakePicture` + `FileProvider`), `rememberDocumentUploadLauncher` / `rememberImageUploadLauncher`, serta `KostellaNotificationHelper`.

### Anggota Team - `[Abthal Akbar]` (`[00000121788]`)

**Form Pengajuan Sewa, Notifikasi & Arsitektur Data Offline-First**

- Mengembangkan `ApplicationScreen`, `ApplicationViewModel`, dan `StepIndicator` dengan validasi real-time untuk email, nomor telepon, dan field numerik, serta `NotificationScreen`, `NotificationViewModel`, `NotificationCard`, dan `NotificationItem.kt` dengan filter tagihan dan status pembayaran.
- Mengimplementasikan **Arsitektur Data Offline-First & Sinkronisasi Otomatis**: `KostellaDatabase` (Room v6 dengan `MIGRATION_1_2` s.d. `MIGRATION_5_6`), `KostellaLocalRepository`, `KostellaRepository` (antrean `SyncStatus`, strategi konflik *Last-Write-Wins* + rekonsiliasi stok unit kamar), `NetworkMonitor`, `SyncScheduler`, dan `SyncWorker`.

### Anggota Team - `[Josiah Maximus Suryadi]` (`[00000108749]`)

**Sistem Pembayaran & Integrasi Backend Cloud (Supabase)**

- Mengembangkan `PaymentScreen`, `PaymentViewModel`, dan `Invoice.kt`, termasuk interaksi *copy-to-clipboard* BCA Virtual Account, QRIS, unggah bukti pembayaran, serta status verifikasi.
- Mengimplementasikan **Integrasi Backend Cloud (Supabase)**: `SupabaseConfig`, `SupabaseRemoteDataSource` (CRUD penuh), `AuthRepository`, `ImageRepository` (Storage `kostella-media`), `RemoteDtos`, serta `supabase/schema.sql` (RLS, trigger, indeks, dan RPC `reset_password_direct`).

---

## Project Structure

Package aplikasi: `org.umn.utsmap`

```text
org.umn.utsmap/
├── KostellaApplication.kt
├── MainActivity.kt
├── di/
│   └── AppContainer.kt
├── data/
│   ├── dummy/
│   │   └── DummyData.kt
│   ├── local/
│   │   ├── KostellaDatabase.kt
│   │   ├── LocalMappers.kt
│   │   ├── RoomConverters.kt
│   │   ├── SessionPreferences.kt
│   │   ├── SyncStatus.kt
│   │   ├── dao/
│   │   │   ├── InvoiceDao.kt
│   │   │   ├── KosDao.kt
│   │   │   ├── LocalAccountDao.kt
│   │   │   ├── NotificationDao.kt
│   │   │   ├── RentalApplicationDao.kt
│   │   │   └── RoomUnitDao.kt
│   │   └── entity/
│   │       ├── InvoiceEntity.kt
│   │       ├── KosEntity.kt
│   │       ├── LocalAccountEntity.kt
│   │       ├── NotificationEntity.kt
│   │       ├── RentalApplicationEntity.kt
│   │       └── RoomUnitEntity.kt
│   ├── model/
│   │   ├── ApplicationForm.kt
│   │   ├── Invoice.kt
│   │   ├── Kos.kt
│   │   └── NotificationItem.kt
│   ├── remote/
│   │   ├── AuthRepository.kt
│   │   ├── ImageRepository.kt
│   │   ├── RemoteDtos.kt
│   │   ├── SupabaseConfig.kt
│   │   ├── SupabaseExceptionMapper.kt
│   │   └── SupabaseRemoteDataSource.kt
│   └── repository/
│       ├── KostellaLocalRepository.kt
│       └── KostellaRepository.kt
├── location/
│   └── LocationHelper.kt
├── navigation/
│   ├── NavGraph.kt
│   └── ScreenRoutes.kt
├── notification/
│   └── KostellaNotificationHelper.kt
├── ui/
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Shape.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── components/
│   │   ├── AppImages.kt
│   │   ├── AuthComponents.kt
│   │   ├── EditProfileSheet.kt
│   │   ├── KosCard.kt
│   │   ├── KosMapView.kt
│   │   ├── KostellaBottomBar.kt
│   │   ├── NotificationCard.kt
│   │   ├── OwnerBottomBar.kt
│   │   └── SyncStatusComponents.kt
│   └── screen/
│       ├── account/
│       ├── application/
│       ├── auth/
│       ├── detail/
│       ├── landing/
│       ├── notification/
│       ├── owner/
│       ├── payment/
│       ├── rental/
│       └── search/
├── util/
│   ├── DateTimeUtils.kt
│   ├── ImageStorageHelper.kt
│   └── NetworkMonitor.kt
└── worker/
    ├── SyncScheduler.kt
    └── SyncWorker.kt
```

---

## Demo Screenshots

### 1. Search Screen

Menampilkan daftar kos, search bar, filter chips, dan card listing dengan foto, nama, harga, rating, dan jarak.

![Search Screen](./demo/sc1.png)

### 2. Detail Screen

Menampilkan foto kos, rincian biaya sewa, fasilitas, preview peta, dan tombol **Ajukan Sewa**.

![Detail Screen](./demo/sc2.png)

### 3. Rental Application Screen

Menampilkan form pengajuan sewa, step indicator, ringkasan kos, dan validasi field real-time.

![Rental Application Screen](./demo/sc3.png)

### 4. Payment Screen

Mendemonstrasikan alur pembayaran BCA Virtual Account dan QRIS, termasuk interaksi copy-code, unggah bukti transfer, dan status verifikasi pembayaran.

![Payment Screen](./demo/sc4.png)

### 5. Notifications Screen

Menampilkan notifikasi tagihan dan status pembayaran, dengan filter untuk semua notifikasi, tagihan, dan pembayaran, serta badge status lunas.

![Notifications Screen](./demo/sc5.png)

---

## Technology Stack

| Category | Technology |
|---|---|
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Design System | Material 3 dengan tema custom (`KostellaTheme`) |
| Architecture | MVVM + Unidirectional Data Flow (`AppContainer`, Repository pattern) |
| Navigation | Navigation Compose |
| State Management | `mutableStateOf`, `StateFlow`, `collectAsStateWithLifecycle`, `SavedStateHandle` |
| Local Database | Room (SQLite, v6 + migrations) sebagai *single source of truth* |
| Session Persistence | Jetpack DataStore Preferences (`SessionPreferences`) + Room `local_accounts` |
| Online Database & Backend | Supabase (Auth, PostgREST, Storage, RPC) + Ktor OkHttp & `kotlinx.serialization` |
| Offline-First & Background Sync | WorkManager (`SyncWorker`, `SyncScheduler`) + `ConnectivityManager` (`NetworkMonitor`) |
| Native Device Features | FusedLocationProviderClient (GPS), OSMDroid Maps, Camera (`TakePicture` + `FileProvider`), Document/Photo Picker (`OpenDocument`, `PickVisualMedia`), `NotificationCompat` |
| Image Loading | Coil Compose |
| Unit Testing | JUnit 4 (`KostellaBusinessRulesTest`, `SyncAndNotificationTest`, `LocationDistanceTest`, `SupabaseSerializationAndConfigTest`) |

---

## Getting Started

### Requirements

- Android Studio Hedgehog atau lebih baru
- JDK 17
- Emulator Android atau perangkat Android fisik
- Minimum SDK 27 (Android 8.1), Target/Compile SDK 36
- Proyek Supabase (opsional untuk mode lokal, diperlukan untuk sinkronisasi online multi-perangkat)

### Run the Application

1. Buka proyek di Android Studio.
2. Pastikan JDK 17 sudah dikonfigurasi.
3. Salin `.env.example` menjadi `.env` di root proyek, lalu isi `SUPABASE_URL` dan `SUPABASE_ANON_KEY` (gunakan kunci non-production). File `.env` sudah di-ignore di `.gitignore`.
4. Jalankan skrip `supabase/schema.sql` di **Supabase SQL Editor** untuk mengaktifkan tabel, indeks, trigger profil, bucket storage `kostella-media`, fungsi RPC `reset_password_direct`, dan RLS.
5. Sync proyek Gradle.
6. Jalankan emulator atau hubungkan perangkat Android, lalu pilih **Build & Run** untuk menjalankan Kostelle.
7. Untuk menjalankan unit test:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

Aplikasi akan terbuka pada **Landing Screen** (atau langsung ke beranda Pencari/Pemilik Kos jika sesi login tersimpan di DataStore). Dokumentasi jawaban lengkap terhadap rubrik UAS beserta bukti *code snippet* tersedia pada bagian akhir file `RUBRIC.md`.

© 2026 Kostelle Team - IF570L Lab Mobile Application Programming  
Universitas Multimedia Nusantara
