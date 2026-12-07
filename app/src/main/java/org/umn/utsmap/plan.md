# PLAN.md — Development Roadmap & Architecture Kostella (UAS IF570L)

## 1. PROJECT OVERVIEW

- **App Name:** Kostella (Platform B2B SaaS + Marketplace Kos)
- **Target Package:** `org.umn.utsmap`
- **Tech Stack:**
  - **UI & Architecture:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM (`ViewModel` + `StateFlow` + `AppContainer` DI + `ViewModelProvider.Factory`)
  - **Local Database (SSOT):** Room / SQLite (Modul 7 & 11)
  - **Remote Database & Storage:** Supabase (`postgrest-kt`, `storage-kt`) + Ktor + Kotlinx Serialization + Coil (Modul 10 & 11)
  - **Authentication & Preferences:** Supabase Auth (`auth-kt`) + DataStore Preferences + RLS (Modul 12)
  - **Native Device Features:** GPS (`FusedLocationProviderClient`) & CameraX + EXIF portrait decode + Runtime Permissions (Modul 9 & 10)
  - **Background Sync & Notifications:** WorkManager (`CoroutineWorker` + `NetworkType.CONNECTED`) & Local Notifications (Modul 13)

### Design System

- **Primary Color:** Coklat Hangat / Earthy Brown (`#6F5E4E`)
- **Secondary / Accent Color:** Green (`#10B981`)
- **Surface / Background Color:** Off-white (`#F9FAFB`) & Dark Neutral (`#1E293B`)
- **Typography:** Sans-serif / Inter
- **Visual Style:** Soft card elevation, rounded corners (12dp–16dp), clean outline borders, minimal icons

---

## 2. DIRECTORY STRUCTURE & CHECKLIST STATUS

**Root:** `org.umn.utsmap`

```text
org.umn.utsmap/
│
├── [x] KostellaApplication.kt
├── [x] MainActivity.kt
├── [x] plan.md
│
├── res/
│   └── drawable/
│       ├── [x] ic_launcher_background.xml
│       ├── [x] ic_launcher_foreground.xml
│       ├── [x] kos1.jpg
│       ├── [x] kos2.jpg
│       ├── [x] kos3.jpeg
│       ├── [x] kos4.png
│       ├── [x] map.png
│       └── [x] qris.jpeg
│
├── data/
│   ├── model/
│   │   ├── [x] Kos.kt
│   │   ├── [x] ApplicationForm.kt
│   │   ├── [x] Invoice.kt
│   │   ├── [x] NotificationItem.kt
│   │   └── [x] RentalApplication.kt (CP1)
│   ├── dummy/
│   │   └── [x] DataDummy.kt
│   ├── local/ (CP3 — Room & SQLite)
│   │   ├── [x] KostellaDatabase.kt
│   │   ├── [x] LocalMappers.kt
│   │   ├── [x] RoomConverters.kt
│   │   ├── [x] SyncStatus.kt
│   │   ├── [x] entity/*Entity.kt
│   │   └── [x] dao/*Dao.kt
│   ├── remote/ (CP5 — Supabase)
│   │   ├── [ ] SupabaseConfig.kt
│   │   └── [ ] ImageRepository.kt
│   └── repository/ (CP3 Offline-First Room SSOT -> CP5/CP6 Sync Repo)
│       ├── [x] KostellaLocalRepository.kt
│       ├── [x] KostellaRepository.kt
│       └── [ ] AuthRepository.kt (CP5)
│
├── di/
│   └── [x] AppContainer.kt (CP3)
│
├── location/ (CP4 — Native GPS)
│   └── [x] LocationHelper.kt
│
├── worker/ (CP6 — WorkManager & Notifications)
│   ├── [ ] SyncWorker.kt
│   └── [ ] SyncScheduler.kt
│
├── ui/
│   ├── theme/
│   │   ├── [x] Color.kt
│   │   ├── [x] Shape.kt
│   │   ├── [x] Theme.kt
│   │   └── [x] Type.kt
│   ├── viewmodel/
│   │   └── [x] ViewModelFactory.kt
│   │
│   ├── components/
│   │   ├── [x] AuthComponents.kt
│   │   ├── [x] KosCard.kt
│   │   ├── [x] KostellaBottomBar.kt
│   │   ├── [x] NotificationCard.kt
│   │   └── [x] OwnerBottomBar.kt
│   │
│   └── screen/
│       ├── landing/ (CP1 — Mockup 1)
│       │   ├── [x] LandingScreen.kt
│       │   └── [x] LandingViewModel.kt
│       ├── auth/ (CP2 UI -> CP5 Supabase Auth)
│       │   ├── [x] AuthUiState.kt
│       │   ├── [x] AuthValidator.kt
│       │   ├── [x] AuthViewModel.kt
│       │   ├── [x] LoginScreen.kt
│       │   └── [x] RegisterScreen.kt
│       ├── search/ (CP1 Fix — Mockup 2)
│       │   ├── [x] SearchScreen.kt
│       │   └── [x] SearchViewModel.kt
│       ├── detail/ (CP1 Fix — Mockup 3)
│       │   ├── [x] DetailScreen.kt
│       │   └── [x] DetailViewModel.kt
│       ├── application/ (CP1 Fix — Mockup 4)
│       │   ├── [x] ApplicationScreen.kt
│       │   └── [x] ApplicationViewModel.kt
│       ├── payment/ (CP1 Fix — Mockup 5)
│       │   ├── [x] PaymentScreen.kt
│       │   └── [x] PaymentViewModel.kt
│       ├── notification/ (CP1 Fix — Mockup 6)
│       │   ├── [x] NotificationScreen.kt
│       │   └── [x] NotificationViewModel.kt
│       ├── rental/ (CP1 — Tab "Sewa" Pencari Kos)
│       │   ├── [x] RentalStatusScreen.kt
│       │   └── [x] RentalStatusViewModel.kt
│       ├── account/ (CP1 — Tab "Akun" & Switch Role)
│       │   ├── [x] AccountScreen.kt
│       │   └── [x] AccountViewModel.kt
│       └── owner/ (CP2 — Mockup 7–10 Pemilik Kos)
│           ├── [x] OwnerDashboardScreen.kt
│           ├── [x] OwnerDashboardViewModel.kt
│           ├── [x] ManageRoomsScreen.kt
│           ├── [x] ManageRoomsViewModel.kt
│           ├── [x] OwnerBillingScreen.kt
│           ├── [x] OwnerBillingViewModel.kt
│           ├── [x] OwnerAccountScreen.kt
│           └── [x] OwnerAccountViewModel.kt
│
└── navigation/
    ├── [x] NavGraph.kt
    └── [x] ScreenRoutes.kt
```

---

## 3. UAS CHECKPOINT ROADMAP (Sesuai RUBRIC.md & Modul 7–13)

### CHECKPOINT 1 — Landing Page & Perbaikan Seluruh Fitur UTS (Selesai)
**Target:** Semua flow Pencari Kos dari Landing Page hingga Tagihan Lunas berjalan end-to-end tanpa dead-end atau data hardcoded yang salah.
- [x] **Landing Page (Mockup 1):** Logo & identitas Kostella, tagline utama, ringkasan fitur (otomatisasi penagihan, rekonsiliasi pembayaran, transparansi info kos), serta 2 tombol peran utama (**"Cari Kos"** dan **"Daftar sebagai Pemilik Kos"**).
- [x] **Perbaikan Bottom Navigation (`KostellaBottomBar`):** Hubungkan ke 4 destinasi nyata tanpa dead-end (`Cari` -> `SearchScreen`, `Sewa` -> `RentalStatusScreen`, `Tagihan` -> `NotificationScreen`, `Akun` -> `AccountScreen`).
- [x] **Perbaikan `SearchScreen` & `KosCard`:** Gambar dinamis (`kos1`–`kos4`), tombol favorit aktif, filter interaktif (Budget, Tipe Kos, Fasilitas, Filter Modal), modal preview peta (`map.png`), counter hasil dinamis, serta empty state + reset filter.
- [x] **Perbaikan `DetailScreen`:** Rincian & total biaya dihitung dinamis dari harga kos yang dipilih, layout fasilitas `FlowRow` responsif, status ketersediaan kamar, aksi menu (Favorit/Bagikan), dan meneruskan `kosId` ke `ApplicationScreen`.
- [x] **Perbaikan `ApplicationScreen`:** Terima `kosId` untuk menampilkan ringkasan kos yang benar, pemilih cepat durasi sewa & tanggal mulai, lalu simpan pengajuan sewa + buat tagihan baru di shared repository.
- [x] **Perbaikan `PaymentScreen` & `NotificationScreen`:** Terima `invoiceId` dinamis, update status tagihan menjadi `Lunas` saat verifikasi selesai, tambahkan notifikasi pembayaran otomatis ke `NotificationScreen`, jadikan daftar tagihan reaktif via `StateFlow`, dan dukung klik tagihan tertunggak untuk langsung membayar.
- [x] **Layar Tab `Sewa` & `Akun` + Preview Portal Pemilik:** Menampilkan status pengajuan sewa aktif, ringkasan favorit/profil, serta tombol ganti peran ke Landing Page (dengan portal preview Pemilik Kos menuju Checkpoint 3–4).

### CHECKPOINT 2 — Seluruh Screen Pemilik Kos / Owner SaaS (Mockup 7–10), UI Auth & Guest Mode (Selesai)
**Target:** Semua layar Pencari Kos (termasuk mode Guest untuk jelajah bebas + gate akun saat Ajukan Sewa), Autentikasi (Login/Register), dan Pemilik Kos lengkap tanpa dead-end, terhubung ke shared repository terlebih dahulu sebelum integrasi DB lokal & cloud.
- [x] **Mode Guest Pencari Kos & Gate Ajukan Sewa:** Klik **"Cari Kos"** di Landing langsung masuk ke `SearchScreen` sebagai **Guest** (`AccountScreen`, `RentalStatusScreen`, `NotificationScreen` menampilkan profil/prompt Guest), dan menekan **"Ajukan Sewa"** saat Guest memunculkan dialog wajib daftar/masuk lalu langsung diarahkan ke form pengajuan sewa setelah berhasil masuk.
- [x] **UI Autentikasi (`LoginScreen` & `RegisterScreen`):** Form login & daftar per peran (Pencari Kos / Pemilik Kos) lengkap dengan validasi UI & error banner sesuai Modul 12 (siap disambungkan ke Supabase Auth di CP4).
- [x] **Owner Bottom Navigation:** `Beranda`, `Kamar`, `Tagihan`, `Akun`.
- [x] **Dashboard Pemilik (Mockup 7):** Ringkasan total kamar, kamar terisi, kamar kosong, total pendapatan bulan ini, grafik arus kas sederhana, dan daftar pengajuan sewa masuk (ACC / Tolak -> otomatis update ketersediaan kamar & terbitkan tagihan).
- [x] **Manajemen Kamar & Kos (Mockup 8):** Daftar kos/kamar dengan search & filter status (`Terisi`/`Kosong`), tambah/edit/hapus kos & kamar (konfirmasi dialog hapus) yang langsung sinkron ke daftar kos Pencari Kos.
- [x] **Tagihan, Riwayat Transaksi & Ringkasan Keuangan (Mockup 9–10):** Ringkasan pemasukan lunas vs belum dibayar, riwayat transaksi lunas, verifikasi pembayaran, dan form buat/kirim tagihan bulanan (otomatis muncul di `NotificationScreen` Pencari Kos).
- [x] **Akun Pemilik Kos:** Profil pemilik, ringkasan portofolio, dan tombol logout ke Landing Page (akun Pemilik dan Pencari Kos terpisah penuh).

### CHECKPOINT 3 — Local Database (Room / SQLite) & Offline-First SSOT (Modul 7 & 11) (Selesai)
**Target:** Room sebagai Single Source of Truth (SSOT) sehingga aplikasi 100% bisa dipakai offline.
- [x] Tambahkan plugin `ksp` + `androidx.room` dan dependencies Room ke `libs.versions.toml` & `app/build.gradle.kts` (`room.schemaDirectory`, kompatibel Android SDK 36 & Kotlin 2.2.10).
- [x] Buat `@Entity` untuk `KosEntity`, `RentalApplicationEntity`, `InvoiceEntity`, `NotificationEntity`, `RoomUnitEntity`, dan `LocalAccountEntity` dengan UUID, `syncStatus` (`SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE`), dan `updatedAt` timestamp (`last-write-wins`).
- [x] Buat `*Dao` dengan query `Flow<List<...>>`, `OnConflictStrategy.REPLACE`, `TypeConverters`, dan `KostellaDatabase` (`@Volatile INSTANCE`).
- [x] Buat `AppContainer`, `KostellaLocalRepository`, `ViewModelFactory`, serta `KostellaApplication`, lalu seed data awal ke Room sekali saat install dan hubungkan seluruh UI (Pencari Kos & Pemilik Kos) membaca & menulis dari Room.

### CHECKPOINT 4 — Fitur Native Device: GPS Lokasi Nyata (`FusedLocationProviderClient`) (Modul 9) (Selesai)
**Target:** Integrasi hardware GPS nyata dengan runtime permission (`RequestMultiplePermissions`), perhitungan jarak aktual ke setiap kos, serta fallback yang jelas saat izin ditolak atau GPS belum aktif.
- [x] Tambahkan `play-services-location` ke `libs.versions.toml` & `app/build.gradle.kts`, serta deklarasikan permission `ACCESS_COARSE_LOCATION` dan `ACCESS_FINE_LOCATION` di `AndroidManifest.xml`.
- [x] Tambahkan koordinat `latitude` & `longitude` pada model `Kos`, `KosEntity` (Room), `LocalMappers`, serta utilitas perhitungan jarak Haversine + format jarak (`m` / `km`).
- [x] Implementasikan `LocationHelper` menggunakan `FusedLocationProviderClient` (`getCurrentLocation` + fallback `lastLocation`) tanpa blocking UI.
- [x] Integrasikan tombol aktifkan GPS, filter **Terdekat**, badge jarak aktual di `SearchScreen` & `DetailScreen`, tombol **Buka Rute di Maps**, serta tombol **Ambil Koordinat Saat Ini** di form `ManageRoomsScreen` (Pemilik Kos) lengkap dengan handling status izin ditolak / loading / error.

### CHECKPOINT 5 — Online Database (Supabase), Auth Asli, Storage, DataStore & RLS (Modul 10, 11, 12) (Selesai)
**Target:** Backend online CRUD nyata, autentikasi 2 peran (Pencari Kos & Pemilik Kos) via Supabase Auth, upload foto/dokumen, dan persistensi sesi aman.
- [x] Konfigurasi `BuildConfig.SUPABASE_URL` & `BuildConfig.SUPABASE_ANON_KEY` via `.env` / `.env.example` + Gradle BuildConfig injection (tanpa `local.properties`).
- [x] Tambahkan `supabase-bom` (`postgrest-kt`, `storage-kt`, `auth-kt`), `ktor-client-android`, `kotlinx-serialization`, `coil-compose`, dan `androidx-datastore-preferences`.
- [x] Buat `SupabaseConfig` (`KotlinXSerializer`, `Postgrest`, `Storage`, `Auth` dengan `autoLoadFromStorage` & `alwaysAutoRefresh`) + DTO `@Serializable` (`@SerialName("snake_case")`) + `ImageRepository` (`PickVisualMedia` untuk PFP, foto kos, KTP, dan bukti bayar).
- [x] Sambungkan `AuthRepository`, `AuthValidator`, `Exception.toUserFriendlyMessage()`, `AuthViewModel` ke `LoginScreen`/`RegisterScreen`, observasi `sessionStatus`, DataStore untuk preferensi/role, serta SQL Schema + RLS policies di `supabase/schema.sql`.

### CHECKPOINT 6 — WorkManager Auto-Sync & Notifikasi Lokal (Modul 13 & RUBRIC #4)
**Target:** Sinkronisasi otomatis offline -> online tanpa tombol manual + indikator status sinkronisasi yang jelas.
- [ ] Implementasikan `SyncWorker` (`CoroutineWorker`) yang memproses antrean `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE` dari Room ke Supabase dan pull pembaruan remote (strategi `last-write-wins`, anti-duplikasi via UUID).
- [ ] Implementasikan `SyncScheduler` menggunakan `WorkManager` dengan `Constraints(NetworkType.CONNECTED)` dan `TAG_SYNC`, serta ekspos `getWorkInfosByTagFlow` untuk badge status (`Synced` / `Pending Sync` / `Offline`) dan `LinearProgressIndicator`.
- [ ] Implementasikan notifikasi lokal Android (`POST_NOTIFICATIONS` runtime permission untuk Android 13+) untuk tagihan baru, status ACC pengajuan, dan konfirmasi sinkronisasi berhasil.
