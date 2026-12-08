# FINAL EXAM (UAS) — IF570L Lab Mobile Application Programming
**Odd Semester Academic Year 2026/2027**  
**Study Program Informatics — Faculty of Informatics and Engineering**  
**Universitas Multimedia Nusantara**

- **Subject:** IF570L Lab Mobile Application Programming
- **Lecturer(s):** Alexander Waworuntu, S.Kom., M.T.I. & Ester Lumba, S.Si., M.Kom.
- **Form:** Case Study
- **Time:** 100 minutes (Take Home)

---

## EXAM CONDITIONS / INSTRUCTIONS

1. This lab final exam must be completed in your Assigned groups.
2. Project files must be submitted individually via the e-learning system. Ensure every member of your group uploads the exact same, identical files.
3. Carefully review the list of required files to be submitted.
4. Combine all required files into a single `.zip` archive named: `[GroupName]_[AppName].zip`.

---

## COURSE SUB LEARNING OUTCOMES (SUB-CLO)

| Code | Description | ELO |
|---|---|---|
| Sub-CLO 1 | Students can propose, build, and evaluate a novel mobile application that addresses a real-world business or societal problem, justifying the solution's value proposition and assessing its impact (C6). | ELO 3 |
| Sub-CLO 3 | Students can build mobile applications with a clean, layered (MVVM) architecture, integrating local and remote data sources, and justify their architectural and data-management design decisions (C6, with justification at C5). | ELO 7 |
| Sub-CLO 4 | Students can integrate native device features and background processes into a mobile application, critiquing their impact on application performance and user experience (C6, with critique at C5). | ELO 7 |

---

## EXAM OVERVIEW

This is a group-based practical exam continuing directly from your Midterm Case Study. Each group must **complete the entire application** that was proposed and whose UI layer was built for the midterm, turning it from a UI prototype into a fully working, real-world-ready mobile app.

**Scope:** All course material — Compose Layout, UI Theming, State Management, Navigation, MVVM, Room & SQLite, Ktor/Serialization/Coil, GPS & Camera, online database, Auth/Data Persistence, WorkManager & Notifications.

**Main focus:**
1. All features of the proposed app are completed and working (no dummy-only screens left).
2. At least **1 working native device feature** (real integration, not a mockup).
3. An **online database** (any technology of your choice).
4. **Offline-first capability:** the app remains fully usable without internet, and local data **automatically synchronizes** with the online database once the connection is back.

---

## TASK REQUIREMENTS

### A. Technical Requirements

1. **Complete features** — every core feature promised in your proposal is implemented end-to-end (`UI → ViewModel → data layer`). Navigation between all screens works without dead ends.
2. **Native device feature (minimum 1)** — real integration, e.g., camera, GPS/location, biometric, sensors, notifications, file/media access, etc. It must have a meaningful role in the app's use case (not decorative), with proper permission handling.
3. **Online database (free choice)** — e.g., Supabase, Firebase, Appwrite, or your own backend/REST API. Must support at least Create, Read, Update, and Delete (CRUD) on the app's main data.
4. **Offline-first with automatic sync:**
   - Local database (Room/SQLite or equivalent) is the app's **single source of truth**; the UI reads from local data.
   - All main CRUD operations work **while offline**; changes made offline are queued.
   - When connectivity returns, queued changes are **synchronized automatically** (e.g., WorkManager or connectivity observer) without the user pressing any manual button.
   - Handle basic conflict/duplication cases (e.g., no duplicate records after repeated sync; define and explain your conflict strategy).
   - Show a sync status indicator to the user (e.g., synced / pending / offline).
5. **Architecture** — MVVM with clearly separated layers (UI, ViewModel, Repository, local and remote data sources). Be prepared to justify your design decisions.
6. **Authentication / data persistence** — if relevant to your app, implement login/session persistence (e.g., DataStore).
7. **UI/UX** — keep the custom Material 3 theme from the midterm, refined based on feedback; handle loading, empty, and error states.

### B. Non-Technical Requirements

1. **Showcase Video** — create a video that presents your app as a finished work. It must contain documentation of the process of building the app (e.g., ideation, design, coding, testing, teamwork moments) and show how the app is used in everyday life. Creativity is part of the assessment.
2. **HKI (Intellectual Property Rights) registration documents** — prepare the complete documents required to register your app as a copyrighted work (software). The detailed checklist and templates will be provided by the lecturer.

---

## SUBMISSION REQUIREMENTS

Each group must submit (all inside one `.zip`):
1. **Android Studio Project** — complete project folder (source code). Remove the `build/` folders; do not include secret keys in plain form that cannot be revoked (use a non-production key for the online database).
2. **APK file** — a working, installable APK built from the project.
3. **Demo Video (max 5 minutes)** — demonstrate the app and explain your claims against the technical rubric: show each completed feature, the native feature, online database CRUD, and offline-first behavior (`turn off internet → use the app → turn internet back on → show automatic sync`), plus architecture explanation.
4. **Showcase Video** — see Non-Technical Requirements.
5. **HKI Document Completeness** — complete set of documents for HKI registration.

---

## GRADING RUBRIC

### GENERAL RUBRIC

| No. | Criterion | Weight |
|---|---|---|
| **TECHNICAL (60)** | | |
| 1 | Feature Completeness & Functionality | 12 |
| 2 | Native Device Feature Integration | 8 |
| 3 | Online Database (CRUD & Remote Integration) | 10 |
| 4 | Offline-First & Automatic Sync | 15 |
| 5 | Architecture & Code Quality (MVVM) | 8 |
| 6 | UI/UX Quality & Robustness | 7 |
| **NON-TECHNICAL (40)** | | |
| 7 | Showcase Video (process, daily-life usage, creativity) | 20 |
| 8 | HKI Document Completeness | 15 |
| 9 | Demo Video & Submission Completeness | 5 |
| | **Total** | **100** |

---

### DETAILED RUBRIC – TECHNICAL

#### 1. Feature Completeness & Functionality (Weight 12)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | App does not run/install, or no features beyond the midterm UI. |
| Poor | 2 | Less than half of the proposed features work; many screens still dummy-only; frequent crashes. |
| Satisfactory | 6 | About half to most features work, but several core features are incomplete or fail in common scenarios. |
| Good | 9 | Nearly all proposed features work end-to-end; minor bugs that do not block the main flow. |
| Excellent | 12 | All proposed features work end-to-end, stable across the main and edge flows; the app solves the problem stated in the proposal. |

#### 2. Native Device Feature Integration (Weight 8)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No native feature, or only a UI mockup. |
| Poor | 2 | Native feature present but crashes/unreliable; permission not handled. |
| Satisfactory | 6 | Native feature works but is not meaningfully tied to the app's use case, or permission denial is not handled. |
| Good | 9 | At least 1 native feature works reliably with proper runtime-permission handling and supports the app's use case. |
| Excellent | 12 | Native feature(s) are well integrated into the core flow, handle permissions/denial/lifecycle correctly, and the group can critique their impact on performance/battery/UX. |

#### 3. Online Database (Weight 10)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No online database; data only local/dummy. |
| Poor | 2 | Online database connected but only one operation works (e.g., read only), or data is hardcoded. |
| Satisfactory | 6 | CRUD partially works; errors (network failure, empty response) not handled. |
| Good | 9 | Full CRUD works against the online database for the main data; basic error handling. |
| Excellent | 12 | Full CRUD for all main entities, clean remote data source (DTO mapping, serialization), proper error/loading handling, and basic security (no exposed secrets, sensible access rules/auth). |

#### 4. Offline-First & Automatic Sync (Weight 15)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | App fails or shows nothing without internet. |
| Poor | 2 | Local storage exists but the app is only partly usable offline; no sync back to the online database. |
| Satisfactory | 6 | Read works offline from local data, but offline create/update/delete is not supported, or sync requires a manual action. |
| Good | 9 | Full CRUD works offline with local data as the UI source; changes sync automatically when back online; minor issues (e.g., duplicates or missing status indicator). |
| Excellent | 12 | Local DB is the single source of truth; offline changes are queued and synced automatically and reliably (no duplicates/data loss); conflict strategy defined and explained; sync status visible to the user; behavior proven in the demo video (offline → online). |

#### 5. Architecture & Code Quality — MVVM (Weight 8)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | All logic is inside composables; no layering. |
| Poor | 2 | ViewModel exists but business/data logic is still mixed in the UI. |
| Satisfactory | 6 | Layers partially separated; Repository missing or inconsistently used; weak justification. |
| Good | 9 | Clear MVVM layers (UI, ViewModel, Repository, local/remote sources); reasonable naming and structure. |
| Excellent | 12 | Clean, consistent layered architecture with unidirectional data flow, clear separation of concerns, readable code, and well-justified architectural/data-management decisions. |

#### 6. UI/UX Quality & Robustness (Weight 7)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | UI broken or reverted to default template. |
| Poor | 2 | Inconsistent UI; no loading/empty/error states. |
| Satisfactory | 6 | Consistent theme, but states (loading/empty/error) partly missing; limited responsiveness. |
| Good | 9 | Consistent custom theme, handles most states, usable on different screen sizes. |
| Excellent | 12 | Polished, user-centered UI refined from feedback; all states handled; responsive; smooth interaction. |

---

### DETAILED RUBRIC – NON-TECHNICAL

#### 7. Showcase Video (Weight 20)
Assessed aspects:
- **(a) process documentation** (ideation → design → development → testing → teamwork)
- **(b) real-life usage** (how the app is used in daily life, with a believable scenario)
- **(c) creativity & originality** (storytelling, concept, visual/audio style)
- **(d) production quality** (clear audio, readable visuals, editing)

| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No showcase video submitted, or it is merely a copy of the demo video. |
| Poor | 2 | Video present but contains only a screen recording; little/no process documentation or daily-life context; poor audio/visual. |
| Satisfactory | 6 | Contains some process documentation or some usage scenarios but not both; story is generic; production quality is average. |
| Good | 9 | Contains both process documentation and daily-life usage; clear storyline; good production quality; within time limit. |
| Excellent | 12 | Compelling and original storytelling; complete and engaging process documentation; realistic daily-life usage that shows the app's value; excellent creativity and production quality; within time limit. |

#### 8. HKI Document Completeness (Weight 15)
Assessed on the completeness, correctness, and consistency of every document in the checklist provided by the lecturer (e.g., creator data form, work description, user manual, originality statement, copyright transfer statement if applicable, work sample such as screenshots/source-code excerpts).

| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | No HKI documents submitted. |
| Poor | 2 | Less than half of the required documents; many incomplete or inconsistent. |
| Satisfactory | 6 | About half to most documents present, but several are incomplete or contain errors (names, titles, descriptions inconsistent). |
| Good | 9 | All documents present and mostly correct; minor omissions. |
| Excellent | 12 | All documents complete, accurate, consistent with the submitted app, neatly formatted, and ready to be filed. |

#### 9. Demo Video & Submission Completeness (Weight 5)
| Level | Points | Description |
|---|---|---|
| Non-existent | 0 | One or more required files are missing entirely (project, APK, demo video, showcase video, or HKI documents). |
| Poor | 2 | All files present but severely incomplete (APK fails to install; demo does not show the app working). |
| Satisfactory | 6 | All present, but the demo video does not map claims to the technical rubric or does not show offline/sync behavior. |
| Good | 9 | All present and functional; demo video covers most technical rubric claims within the time limit. |
| Excellent | 12 | All present, polished, correctly named/zipped; demo video (≤ 5 min) systematically demonstrates every technical rubric criterion, including offline → online automatic sync. |

---

## ANSWERS & CODE EVIDENCE (KOSTELLE UAS)

Berikut adalah jawaban lengkap untuk setiap capaian dan kriteria teknis pada rubrik di atas, disertai bukti potongan kode (*code snippet*) aktual dari proyek **Kostelle** (`org.umn.utsmap`).

---

### A. Jawaban Capaian Pembelajaran (Sub-CLO)

#### 1. Sub-CLO 1 — Solusi Masalah Nyata & Dampak Bisnis/Sosial
**Jawaban:**
**Kostelle** mengatasi dua masalah nyata sekaligus di ekosistem indekos mahasiswa: (1) kesulitan pencari kos membandingkan jarak riil ke kampus, transparansi komponen biaya bulanan (sewa kamar + listrik + air + laundry), dan memantau status pengajuan/tagihan; serta (2) kesulitan pemilik kos mengelola ketersediaan unit kamar secara akurat, memverifikasi pembayaran, dan menagih penyewa tanpa pencatatan manual terpisah. Nilai tambah utamanya adalah desain **offline-first** sehingga pencari maupun pemilik tetap dapat melihat data, mencatat pengajuan, atau memperbarui status kamar saat sinyal lemah, lalu otomatis tersinkron ke cloud (**Supabase**) begitu koneksi pulih.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/data/model/Kos.kt` & `data/repository/KostellaRepository.kt`):
```kotlin
fun submitApplication(kosId: Int, form: ApplicationForm): Result<RentalApplication> {
    val cleanEmail = form.email.trim().lowercase()
    if (hasPendingApplication(cleanEmail) || hasPendingApplication()) {
        return Result.failure(
            IllegalStateException(
                "Anda masih memiliki pengajuan sewa berstatus Pending. Tunggu keputusan pemilik sebelum mengajukan sewa lagi."
            )
        )
    }
    ...
}
```

#### 2. Sub-CLO 3 — Arsitektur MVVM Berlapis & Keputusan Manajemen Data
**Jawaban:**
Aplikasi menerapkan arsitektur **MVVM berlapis** dengan aliran data searah (*Unidirectional Data Flow*):
1. **UI Layer (`ui/screen/**`, `ui/components/**`)**: Composable membaca `StateFlow` lewat `collectAsStateWithLifecycle()` tanpa menyentuh database/API secara langsung.
2. **ViewModel Layer (`*ViewModel.kt`)**: Menggabungkan aliran data dari Repository (`combine` + `stateIn`), memvalidasi form, dan memicu aksi bisnis.
3. **Repository Layer (`KostellaRepository.kt`, `KostellaLocalRepository.kt`)**: Menjadi gerbang tunggal data; memprioritaskan penulisan & pembacaan ke **Room** terlebih dahulu agar UI responsif dan bebas ketergantungan jaringan.
4. **Data Source Layer**:
   - **Lokal:** `KostellaDatabase` (Room SQLite v6) sebagai *single source of truth* + `SessionPreferences` (**DataStore Preferences**) untuk persistensi sesi/role offline.
   - **Remote:** `SupabaseRemoteDataSource`, `AuthRepository`, dan `ImageRepository` melalui Ktor OkHttp.

**Justifikasi Keputusan:** Memilih **Room + WorkManager + Supabase** membuat UI tetap instan (0 ms network wait) dan aman terhadap kondisi offline/jaringan tidak stabil dibandingkan langsung menembak REST API dari ViewModel.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/di/AppContainer.kt`):
```kotlin
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val database: KostellaDatabase by lazy { KostellaDatabase.getDatabase(appContext) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(appContext) }
    val remoteDataSource: SupabaseRemoteDataSource by lazy { SupabaseRemoteDataSource() }
    val authRepository: AuthRepository by lazy {
        AuthRepository(remoteDataSource = remoteDataSource, sessionPreferences = sessionPreferences)
    }
    val localRepository: KostellaLocalRepository by lazy {
        KostellaLocalRepository(
            kosDao = database.kosDao(),
            roomUnitDao = database.roomUnitDao(),
            applicationDao = database.rentalApplicationDao(),
            invoiceDao = database.invoiceDao(),
            notificationDao = database.notificationDao(),
            localAccountDao = database.localAccountDao()
        )
    }
}
```

#### 3. Sub-CLO 4 — Integrasi Fitur Native & Background Process (+ Kritik Performa/Baterai/UX)
**Jawaban:**
Aplikasi mengintegrasikan **GPS (`FusedLocationProviderClient`) + Peta `OSMDroid`**, **Kamera (`TakePicture` + `FileProvider`)**, **Document/Media Picker (`OpenDocument` & `PickVisualMedia`)**, **System Notifications (`NotificationCompat`)**, serta proses latar belakang **WorkManager (`SyncWorker`)**.

**Kritik Dampak terhadap Performa, Baterai, dan UX:**
- **Baterai & Performa:** `LocationHelper` memakai `Priority.PRIORITY_BALANCED_POWER_ACCURACY` untuk pembacaan awal dan menutup `LocationCallback` secara otomatis melalui `awaitClose` saat flow tidak lagi dikumpulkan; `KosMapView` meneruskan lifecycle `ON_PAUSE`/`ON_RESUME`/`onDetach()` ke `MapView` agar rendering tile tidak membebani memori/baterai di background. `SyncWorker` memakai `Constraints(NetworkType.CONNECTED)` + `BackoffPolicy.EXPONENTIAL` agar OS tidak membangunkan radio jaringan ketika perangkat offline.
- **UX:** Penolakan izin lokasi, kamera, maupun notifikasi tidak menyebabkan crash; aplikasi selalu menampilkan pesan edukatif dan opsi fallback (misal jika izin kamera ditolak, pengguna tetap bisa mengunggah file KTP lewat `OpenDocument`).

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/location/LocationHelper.kt` & `worker/SyncScheduler.kt`):
```kotlin
awaitClose {
    client.removeLocationUpdates(callback)
}
```
```kotlin
private val connectedConstraints: Constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()
```

---

### B. Jawaban Kriteria Teknis (Grading Rubric 1–6)

#### 1. Feature Completeness & Functionality (Bobot 12)
**Jawaban:**
Seluruh alur fitur untuk **Pencari Kos** dan **Pemilik Kos** berjalan penuh end-to-end tanpa layar dummy maupun navigasi buntu:
- Pencari Kos dapat mencari/memfilter kos, melihat peta interaktif, melihat detail kos dengan stok kamar akurat, mengajukan sewa (dengan aturan blokir pengajuan ganda selama masih `Pending`), membatalkan pengajuan `Pending` secara mandiri, mengunggah bukti bayar (BCA VA / QRIS), memantau tagihan & notifikasi, serta mengelola profil.
- Pemilik Kos dapat memantau dashboard & cashflow, menyetujui/menolak pengajuan sewa (otomatis menerbitkan tagihan bulanan sesuai durasi & mengisi unit kamar), melakukan CRUD properti kos serta mengelola status unit kamar (mengosongkan kamar otomatis membatalkan status hunian dan tagihan aktif penyewa terkait), membuat tagihan baru, serta mengonfirmasi lunas secara manual.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/navigation/NavGraph.kt` & `data/repository/KostellaRepository.kt`):
```kotlin
composable(route = ScreenRoutes.Search.route) {
    SearchScreen(
        onKosClick = { kosId -> navController.navigate(ScreenRoutes.Detail.createRoute(kosId)) },
        onTabSelected = navigateToTenantTab
    )
}
...
composable(route = ScreenRoutes.OwnerManageRooms.route) {
    ManageRoomsScreen(onTabSelected = navigateToOwnerTab)
}
```
```kotlin
fun cancelPendingApplicationByTenant(applicationId: String): Result<Unit> {
    val target = _applications.value.find { it.id == applicationId }
        ?: return Result.failure(IllegalStateException("Pengajuan sewa tidak ditemukan."))
    if (!isPendingApplicationStatus(target.status)) {
        return Result.failure(IllegalStateException("Hanya pengajuan berstatus Pending yang dapat dibatalkan."))
    }
    val updatedApp = target.copy(status = "Dibatalkan")
    _applications.update { list -> list.map { app -> if (app.id == applicationId) updatedApp else app } }
    ...
}
```

#### 2. Native Device Feature Integration (Bobot 8)
**Jawaban:**
Terdapat 4 fitur native perangkat yang terintegrasi nyata:
1. **GPS (`FusedLocationProviderClient`) & OpenStreetMap (`OSMDroid`)**: Meminta runtime permission `ACCESS_COARSE_LOCATION` & `ACCESS_FINE_LOCATION`, menghitung jarak Haversine nyata dari koordinat pengguna ke tiap kos, serta merender pin kos + lokasi pengguna di peta.
2. **Kamera (`ActivityResultContracts.TakePicture` + `FileProvider`)**: Memotret KTP langsung di `ApplicationScreen` dengan permintaan runtime permission `Manifest.permission.CAMERA` serta file sementara terisolasi di cache `FileProvider`.
3. **Document & Media Picker (`OpenDocument` & `PickVisualMedia`)**: Melampirkan file KTP (gambar/PDF), bukti pembayaran, foto kos, dan foto profil tanpa perlu izin storage luas.
4. **Notifikasi Sistem (`NotificationCompat` + `POST_NOTIFICATIONS`)**: Mengirim notifikasi lokal berkanal (`CHANNEL_BILLING_ID` & `CHANNEL_SYNC_ID`) dengan penanganan izin Android 13+.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/ui/components/AppImages.kt` & `app/src/main/AndroidManifest.xml`):
```kotlin
val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted) launchCameraInternal() else onPermissionDenied()
}
...
val tempFile = ImageStorageHelper.createCameraTempImageFile(context, prefix)
pendingCapturePath = tempFile.absolutePath
val authority = "${context.packageName}.fileprovider"
val outputUri = FileProvider.getUriForFile(context, authority, tempFile)
takePictureLauncher.launch(outputUri)
```
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

#### 3. Online Database — CRUD & Remote Integration (Bobot 10)
**Jawaban:**
Aplikasi terhubung ke **Supabase** (PostgreSQL + Auth + Storage + RPC) dengan dukungan **CRUD penuh** pada seluruh entitas utama (`profiles`, `kos`, `room_units`, `rental_applications`, `invoices`, `notifications`):
- **Create & Update:** `upsertKos`, `upsertRoomUnits`, `upsertApplication`, `upsertInvoice`, `upsertInvoices`, `upsertNotification`, `upsertProfile`, plus upload file media ke bucket `kostella-media`.
- **Read:** `fetchAllKos`, `fetchRoomUnits`, `fetchApplications`, `fetchInvoices`, `fetchNotifications`, `fetchProfile`.
- **Delete:** `softDeleteKos` serta soft-delete unit kamar (`is_deleted = true`).
- **DTO & Error Handling:** Seluruh payload memakai model `@Serializable` dengan `@SerialName` (`RemoteDtos.kt`), `safeRemoteCall` yang menjaga coroutine cancellation, dan `SupabaseExceptionMapper.kt` untuk pesan error ramah pengguna.
- **Keamanan:** `SUPABASE_URL` dan `SUPABASE_ANON_KEY` disuntikkan melalui `.env` -> `BuildConfig` (tidak ada key hardcoded di kode sumber), serta tabel dilindungi kebijakan RLS di `supabase/schema.sql`.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/data/remote/SupabaseRemoteDataSource.kt` & `app/build.gradle.kts`):
```kotlin
suspend fun upsertKos(kos: KosDto): Result<Unit> = withContext(Dispatchers.IO) {
    val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
    safeRemoteCall {
        supabase.from("kos").upsert(kos)
        Unit
    }
}

suspend fun softDeleteKos(kosId: Int, updatedAt: Long): Result<Unit> = withContext(Dispatchers.IO) {
    val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
    safeRemoteCall {
        supabase.from("kos").update({
            set("is_deleted", true)
            set("updated_at", updatedAt)
        }) { filter { eq("id", kosId) } }
        Unit
    }
}
```
```kotlin
buildConfigField("String", "SUPABASE_URL", "\"${escapeBuildConfigString(supabaseUrl)}\"")
buildConfigField("String", "SUPABASE_ANON_KEY", "\"${escapeBuildConfigString(supabaseAnonKey)}\"")
```

#### 4. Offline-First & Automatic Sync (Bobot 15)
**Jawaban:**
1. **Room sebagai Single Source of Truth:** UI mengobservasi `StateFlow` yang dialirkan langsung dari Room DAO (`KostellaLocalRepository`). Saat offline, seluruh operasi (pengajuan sewa, pembatalan, kelola kos/kamar, tagihan, bukti bayar) tetap tersimpan di SQLite lokal dan langsung memperbarui UI.
2. **Antrean Perubahan (`SyncStatus`):** Setiap entity memiliki kolom `syncStatus` (`SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE`) dan `updatedAt`.
3. **Automatic Sync Tanpa Tombol Manual:** `NetworkMonitor` (`ConnectivityManager.registerDefaultNetworkCallback`) otomatis memanggil `SyncScheduler.enqueueImmediateSync(context)` ketika koneksi internet kembali aktif, ditambah sinkronisasi periodik WorkManager tiap 15 menit.
4. **Strategi Konflik & Anti-Duplikasi:**
   - Setiap record memakai `uuid` deterministik/unik sehingga operasi `upsert` di Supabase bersifat idempoten (tidak membuat duplikat meski sync diulang).
   - Pada proses merge remote-ke-lokal (`mergeRemote*`), perubahan lokal yang masih berstatus antrean (`syncStatus != SYNCED`) diproteksi dan menggunakan perbandingan timestamp **Last-Write-Wins (`remote.updatedAt >= local.updatedAt`)** serta serialisasi eksekusi menggunakan `syncMutex`.
5. **Indikator Status Sync:** Ditampilkan konsisten di top bar tiap layar utama melalui `SyncStatusPill` (Synced, Syncing, Pending count, Offline, Local-only) dan `SyncProgressStrip`.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/util/NetworkMonitor.kt` & `data/repository/KostellaRepository.kt`):
```kotlin
private fun updateConnectivity(connectivityManager: ConnectivityManager) {
    val wasOnline = _isOnline.value
    val nowOnline = checkCurrentOnline(connectivityManager)
    _isOnline.value = nowOnline
    if (!wasOnline && nowOnline) {
        onRestoredCallback?.invoke()
    }
}
```
```kotlin
val pendingUnits = repo.getPendingSyncRoomUnits()
if (pendingUnits.isNotEmpty()) {
    val touchedKosIds = pendingUnits.map { it.kosId }.distinct()
    val unitsToUpload = (pendingUnits + touchedKosIds.flatMap { repo.getRoomUnitsByKosOnce(it) })
        .associateBy { it.uuid }
        .values
        .toList()
    remote.upsertRoomUnits(unitsToUpload.map { it.toRemoteDto() })
        .onSuccess { pendingUnits.forEach { repo.markRoomUnitSynced(it.uuid) } }
}
```

#### 5. Architecture & Code Quality — MVVM & Session Persistence (Bobot 8)
**Jawaban:**
Proyek memisahkan lapisan secara tegas ke dalam `ui/screen/**` (Compose UI), `*ViewModel.kt` (pengelola state layar berbasis `StateFlow`), `KostellaRepository` & `KostellaLocalRepository` (mediator sumber data), serta `data/local` (Room & `SessionPreferences` DataStore) dan `data/remote` (Supabase). Persistensi login disimpan di **DataStore Preferences** (`SessionPreferences`) dan tabel `local_accounts`, sehingga status login dan peran pengguna tetap terjaga setelah aplikasi ditutup maupun dalam mode offline.

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/ui/screen/detail/DetailViewModel.kt` & `data/local/SessionPreferences.kt`):
```kotlin
val kos: StateFlow<Kos> = combine(
    KostellaRepository.kosList,
    KostellaRepository.roomUnits
) { list, units ->
    val reconciled = KostellaRepository.reconcileKosWithRoomUnits(list, units)
    reconciled.find { it.id == kosId } ?: reconciled.firstOrNull() ?: DummyData.kosList.first()
}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KostellaRepository.getKosById(kosId))
```
```kotlin
suspend fun saveAuthenticatedSession(userId: String, email: String, fullName: String, role: String) {
    appContext.kostellaDataStore.edit { prefs ->
        prefs[Keys.ACTIVE_ROLE] = role
        prefs[Keys.IS_GUEST] = false
        prefs[Keys.USER_ID] = userId
        prefs[Keys.EMAIL] = email
        prefs[Keys.FULL_NAME] = fullName
    }
}
```

#### 6. UI/UX Quality & Robustness (Bobot 7)
**Jawaban:**
Antarmuka mempertahankan tema Material 3 custom (`KostellaTheme` dengan palet *EarthyBrown*, *MutedGreen*, *WarmSand*, dan *SurfaceWarm*), mendukung *edge-to-edge* (`enableEdgeToEdge()`), pembatasan lebar responsif (`Modifier.widthIn(max = ...)`), `FlowRow` untuk filter/fasilitas adaptif, penanganan state **loading** (`CircularProgressIndicator`, `SyncProgressStrip`), **empty state**, **error banner** (`MessageBanner`), serta penyegaran manual intuitif lewat gesture *pull-to-refresh* (`KostellaPullToRefreshBox`).

**Bukti Snippet Code** (`app/src/main/java/org/umn/utsmap/ui/components/SyncStatusComponents.kt` & `ui/theme/Theme.kt`):
```kotlin
PullToRefreshBox(
    isRefreshing = refreshing,
    onRefresh = {
        localRefreshing = true
        sawSyncStart = isSyncing
        onRefresh()
    },
    state = pullState,
    modifier = modifier,
    ...
)
```
```kotlin
@Composable
fun KostellaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
```

