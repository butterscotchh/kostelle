package org.umn.utsmap.data.repository

import android.content.Context
import androidx.work.WorkInfo
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.umn.utsmap.data.dummy.DummyData
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.local.SessionPreferences
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.entity.LocalAccountEntity
import org.umn.utsmap.data.local.entity.RoomUnitEntity
import org.umn.utsmap.data.local.toDomain
import org.umn.utsmap.data.local.toEntity
import org.umn.utsmap.data.model.ApplicationForm
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.model.NotificationItem
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.model.parseDurationMonths
import org.umn.utsmap.data.remote.AuthOutcome
import org.umn.utsmap.data.remote.AuthRepository
import org.umn.utsmap.data.remote.ImageRepository
import org.umn.utsmap.data.remote.SupabaseConfig
import org.umn.utsmap.data.remote.SupabaseRemoteDataSource
import org.umn.utsmap.data.remote.toLocalEntity
import org.umn.utsmap.data.remote.toRemoteDto
import org.umn.utsmap.data.remote.toUserFriendlyMessage
import org.umn.utsmap.di.AppContainer
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.notification.KostellaNotificationHelper
import org.umn.utsmap.util.DateTimeUtils
import org.umn.utsmap.util.NetworkMonitor
import org.umn.utsmap.worker.SyncScheduler

enum class UserRole {
    NONE,
    TENANT,
    OWNER
}

fun isPendingApplicationStatus(status: String): Boolean {
    return status.equals("Pending", ignoreCase = true) ||
        status.equals("Menunggu ACC", ignoreCase = true)
}

data class UserSession(
    val isLoggedIn: Boolean = false,
    val isGuest: Boolean = false,
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val profileImageUri: String = "",
    val role: UserRole = UserRole.NONE
)

data class RegisteredAccount(
    val email: String,
    val fullName: String,
    val role: UserRole,
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val profileImageUri: String = ""
)

data class SyncUiState(
    val isSyncing: Boolean = false,
    val isOnline: Boolean = true,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val workState: WorkInfo.State? = null,
    val lastSyncedAtLabel: String = "",
    val lastError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
object KostellaRepository {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbWriteDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val syncMutex = Mutex()
    private val authMutex = Mutex()

    @Volatile
    private var resyncRequestedDuringSync = false

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var syncObserversAttached = false

    @Volatile
    private var localRepository: KostellaLocalRepository? = null

    @Volatile
    private var remoteDataSource: SupabaseRemoteDataSource? = null

    @Volatile
    private var authRepository: AuthRepository? = null

    @Volatile
    private var sessionPreferences: SessionPreferences? = null

    private val _userSession = MutableStateFlow(UserSession())
    val userSession: StateFlow<UserSession> = _userSession.asStateFlow()

    private val _activeRole = MutableStateFlow(UserRole.NONE)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private var pendingRentKosId: Int? = null

    private val registeredAccounts = mutableMapOf<String, RegisteredAccount>()

    private val _kosList = MutableStateFlow(DummyData.kosList)
    val kosList: StateFlow<List<Kos>> = _kosList.asStateFlow()

    private val _roomUnits = MutableStateFlow<List<RoomUnitEntity>>(emptyList())
    val roomUnits: StateFlow<List<RoomUnitEntity>> = _roomUnits.asStateFlow()

    private val _applications = MutableStateFlow(DummyData.initialApplications)
    val applications: StateFlow<List<RentalApplication>> = _applications.asStateFlow()

    private val _invoices = MutableStateFlow(DummyData.invoiceList)
    val invoices: StateFlow<List<Invoice>> = _invoices.asStateFlow()

    private val _notifications = MutableStateFlow(DummyData.notificationList)
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _syncState = MutableStateFlow(
        SyncUiState(
            isOnline = NetworkMonitor.isOnline.value,
            isSupabaseConfigured = SupabaseConfig.isConfigured
        )
    )
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _gpsState = MutableStateFlow<GpsUiState>(GpsUiState.Idle)
    val gpsState: StateFlow<GpsUiState> = _gpsState.asStateFlow()

    @Volatile
    private var highestKosId = 0

    @Volatile
    private var locationUpdatesJob: Job? = null

    private fun LocalAccountEntity.toRegisteredAccount(): RegisteredAccount = RegisteredAccount(
        email = email,
        fullName = fullName,
        role = if (role == UserRole.OWNER.name) UserRole.OWNER else UserRole.TENANT,
        phoneNumber = phoneNumber,
        address = address,
        occupationOrBusiness = occupationOrBusiness,
        emergencyOrBankInfo = emergencyOrBankInfo,
        bio = bio,
        profileImageUri = profileImageUri
    )

    private fun RegisteredAccount.toUserSession(userId: String): UserSession = UserSession(
        isLoggedIn = true,
        isGuest = false,
        userId = userId,
        fullName = fullName,
        email = email,
        phoneNumber = phoneNumber,
        address = address,
        occupationOrBusiness = occupationOrBusiness,
        emergencyOrBankInfo = emergencyOrBankInfo,
        bio = bio,
        profileImageUri = profileImageUri,
        role = role
    )

    @Synchronized
    fun attachContainer(container: AppContainer) {
        if (appContext == null) {
            appContext = container.appContext
        }
        if (remoteDataSource == null) {
            remoteDataSource = container.remoteDataSource
        }
        if (authRepository == null) {
            authRepository = container.authRepository
        }
        if (sessionPreferences == null) {
            sessionPreferences = container.sessionPreferences
        }
        attachLocalRepository(container.localRepository)

        if (!syncObserversAttached) {
            syncObserversAttached = true
            val ctx = container.appContext
            ioScope.launch {
                NetworkMonitor.isOnline.collect { online ->
                    _syncState.update { it.copy(isOnline = online) }
                }
            }
            ioScope.launch {
                SyncScheduler.observeSyncWorkState(ctx).collect { workState ->
                    _syncState.update {
                        it.copy(
                            workState = workState,
                            isSyncing = syncMutex.isLocked || workState == WorkInfo.State.RUNNING
                        )
                    }
                }
            }
        }
    }

    @Synchronized
    fun attachLocalRepository(repo: KostellaLocalRepository) {
        if (localRepository != null) return
        localRepository = repo

        ioScope.launch(dbWriteDispatcher) {
            repo.seedInitialDataIfNeeded()
            highestKosId = maxOf(highestKosId, repo.getMaxKosId())
            repo.getAllAccountsOnce().forEach { account ->
                registeredAccounts[account.email.lowercase()] = account.toRegisteredAccount()
            }

            restorePersistedSession(repo)
            observeSupabaseSessionStatus(repo)
            if (!_userSession.value.isLoggedIn) {
                refreshPublicCatalogFromRemote()
            }

            ioScope.launch {
                kotlinx.coroutines.flow.combine(repo.allKos, repo.allRoomUnits) { kosEntities, unitEntities ->
                    val maxEntityId = kosEntities.maxOfOrNull { it.id } ?: 0
                    if (maxEntityId > highestKosId) {
                        highestKosId = maxEntityId
                    }
                    _roomUnits.value = unitEntities
                    reconcileKosWithRoomUnits(
                        kosList = kosEntities.map { it.toDomain() },
                        roomUnits = unitEntities
                    )
                }.collect { reconciled ->
                    _kosList.value = reconciled
                }
            }
            ioScope.launch {
                repo.allApplications.collect { entities ->
                    _applications.value = entities.map { it.toDomain() }
                }
            }
            ioScope.launch {
                repo.allInvoices.collect { entities ->
                    _invoices.value = entities.map { it.toDomain() }
                }
            }
            ioScope.launch {
                repo.allNotifications.collect { entities ->
                    _notifications.value = entities.map { it.toDomain() }
                }
            }
            ioScope.launch {
                repo.allAccounts.collect { accounts ->
                    accounts.forEach { acc ->
                        registeredAccounts[acc.email.lowercase()] = acc.toRegisteredAccount()
                    }
                }
            }
            ioScope.launch {
                repo.pendingSyncCount.collect { count ->
                    _pendingSyncCount.value = count
                }
            }
        }
    }

    private suspend fun restorePersistedSession(repo: KostellaLocalRepository) {
        val prefsSnapshot = sessionPreferences?.getSnapshot()
        val activeLocal = repo.getActiveAccount()
        when {
            activeLocal != null -> {
                val account = activeLocal.toRegisteredAccount()
                _activeRole.value = account.role
                _userSession.value = account.toUserSession(prefsSnapshot?.userId.orEmpty())
            }
            prefsSnapshot?.isGuest == true -> {
                _activeRole.value = UserRole.TENANT
                _userSession.value = UserSession(
                    isLoggedIn = false,
                    isGuest = true,
                    fullName = "Guest",
                    email = "Belum masuk akun",
                    role = UserRole.TENANT
                )
            }
        }
    }

    private fun observeSupabaseSessionStatus(repo: KostellaLocalRepository) {
        val auth = authRepository ?: return
        if (!auth.isSupabaseConfigured) return
        ioScope.launch {
            auth.sessionStatusFlow.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        if (user != null) {
                            authMutex.withLock {
                                val current = _userSession.value
                                if (!current.isLoggedIn || current.userId != user.id) {
                                    val restored = auth.fetchAccountFromAuthenticatedUser(user)
                                    if (restored != null) {
                                        val (userId, account) = restored
                                        registeredAccounts[account.email.lowercase()] = account
                                        _activeRole.value = account.role
                                        _userSession.value = account.toUserSession(userId)
                                        persistAccountRecord(account)
                                        triggerBackgroundSync()
                                    }
                                }
                            }
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        if (status.isSignOut && _userSession.value.isLoggedIn) {
                            _activeRole.value = UserRole.NONE
                            _userSession.value = UserSession()
                            ioScope.launch(dbWriteDispatcher) {
                                repo.clearActiveAccountSessions()
                            }
                        }
                    }
                    is SessionStatus.RefreshFailure -> {
                        _syncState.update {
                            it.copy(lastError = "Mode offline aktif: sesi lokal dipertahankan.")
                        }
                    }
                    is SessionStatus.Initializing -> Unit
                }
            }
        }
    }

    fun setRole(role: UserRole) {
        _activeRole.value = role
    }

    fun onLocationPermissionDenied(isPermanent: Boolean = false) {
        _gpsState.value = GpsUiState.PermissionDenied(isPermanent = isPermanent)
    }

    fun refreshUserLocation(context: Context) {
        val appContext = context.applicationContext
        if (!LocationHelper.hasLocationPermission(appContext)) {
            locationUpdatesJob?.cancel()
            _gpsState.value = GpsUiState.PermissionDenied(isPermanent = false)
            return
        }
        if (!LocationHelper.isLocationEnabled(appContext)) {
            locationUpdatesJob?.cancel()
            _gpsState.value = GpsUiState.Unavailable("Aktifkan layanan lokasi (GPS) di pengaturan perangkat.")
            return
        }
        if (_gpsState.value !is GpsUiState.Ready) {
            _gpsState.value = GpsUiState.Loading
        }
        ioScope.launch {
            val coords = LocationHelper.fetchCurrentLocation(appContext)
            if (coords != null) {
                _gpsState.value = GpsUiState.Ready(
                    coordinates = coords,
                    updatedAtLabel = DateTimeUtils.formatCurrentTimestamp()
                )
            } else if (_gpsState.value !is GpsUiState.Ready) {
                _gpsState.value = GpsUiState.Unavailable("Koordinat GPS belum ditemukan. Pastikan lokasi perangkat aktif.")
            }
        }
        if (locationUpdatesJob?.isActive != true) {
            locationUpdatesJob = ioScope.launch {
                LocationHelper.observeLocationUpdates(appContext).collect { liveCoords ->
                    _gpsState.value = GpsUiState.Ready(
                        coordinates = liveCoords,
                        updatedAtLabel = DateTimeUtils.formatCurrentTimestamp()
                    )
                }
            }
        }
    }

    fun enterAsGuestTenant() {
        pendingRentKosId = null
        _activeRole.value = UserRole.TENANT
        _userSession.value = UserSession(
            isLoggedIn = false,
            isGuest = true,
            fullName = "Guest",
            email = "Belum masuk akun",
            role = UserRole.TENANT
        )
        ioScope.launch(dbWriteDispatcher) {
            sessionPreferences?.saveGuestSession()
            localRepository?.clearActiveAccountSessions()
        }
        refreshPublicCatalogFromRemote()
    }

    fun setPendingRentKosId(kosId: Int?) {
        pendingRentKosId = kosId
    }

    fun consumePendingRentKosId(): Int? {
        val target = pendingRentKosId
        pendingRentKosId = null
        return target
    }

    suspend fun signInWithRole(email: String, password: String, role: UserRole): AuthOutcome {
        val normalizedEmail = email.trim().lowercase()
        val cached = registeredAccounts[normalizedEmail]
        val authRepo = authRepository ?: return AuthOutcome.Error("Layanan autentikasi belum siap.")
        return authMutex.withLock {
            when (val outcome = authRepo.signIn(normalizedEmail, password, role, cached)) {
                is AuthOutcome.Success -> {
                    val account = outcome.account
                    registeredAccounts[normalizedEmail] = account
                    _activeRole.value = account.role
                    _userSession.value = account.toUserSession(outcome.userId)
                    persistAccountRecord(account)
                    triggerBackgroundSync()
                    outcome
                }
                is AuthOutcome.RequiresEmailConfirmation,
                is AuthOutcome.Error -> outcome
            }
        }
    }

    suspend fun registerWithRole(
        email: String,
        password: String,
        fullName: String,
        role: UserRole
    ): AuthOutcome {
        val normalizedEmail = email.trim().lowercase()
        val cached = registeredAccounts[normalizedEmail]
        val authRepo = authRepository ?: return AuthOutcome.Error("Layanan pendaftaran belum siap.")
        return authMutex.withLock {
            when (val outcome = authRepo.register(normalizedEmail, password, fullName, role, cached)) {
                is AuthOutcome.Success -> {
                    val account = outcome.account
                    registeredAccounts[normalizedEmail] = account
                    _activeRole.value = account.role
                    _userSession.value = account.toUserSession(outcome.userId)
                    persistAccountRecord(account)
                    triggerBackgroundSync()
                    outcome
                }
                is AuthOutcome.RequiresEmailConfirmation,
                is AuthOutcome.Error -> outcome
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phoneNumber: String,
        address: String,
        occupationOrBusiness: String,
        emergencyOrBankInfo: String,
        bio: String,
        profileImageUri: String? = null
    ) {
        val current = _userSession.value
        if (!current.isLoggedIn) return

        val cleanName = fullName.trim().ifBlank { current.fullName }
        val cleanPhone = phoneNumber.trim()
        val cleanAddress = address.trim()
        val cleanOccupation = occupationOrBusiness.trim()
        val cleanExtra = emergencyOrBankInfo.trim()
        val cleanBio = bio.trim()
        val resolvedImageUri = profileImageUri ?: current.profileImageUri

        _userSession.value = current.copy(
            fullName = cleanName,
            phoneNumber = cleanPhone,
            address = cleanAddress,
            occupationOrBusiness = cleanOccupation,
            emergencyOrBankInfo = cleanExtra,
            bio = cleanBio,
            profileImageUri = resolvedImageUri
        )

        val normalizedEmail = current.email.trim().lowercase()
        if (normalizedEmail.isNotBlank()) {
            val accountRecord = RegisteredAccount(
                email = normalizedEmail,
                fullName = cleanName,
                role = current.role,
                phoneNumber = cleanPhone,
                address = cleanAddress,
                occupationOrBusiness = cleanOccupation,
                emergencyOrBankInfo = cleanExtra,
                bio = cleanBio,
                profileImageUri = resolvedImageUri
            )
            registeredAccounts[normalizedEmail] = accountRecord
            persistAccountRecord(accountRecord)
            ioScope.launch {
                val finalImage = ImageRepository.uploadLocalFileToSupabase(
                    localPath = resolvedImageUri,
                    folder = "avatars",
                    fileKey = "pfp"
                ) ?: resolvedImageUri
                val finalRecord = accountRecord.copy(profileImageUri = finalImage)
                if (finalImage != resolvedImageUri) {
                    _userSession.update { it.copy(profileImageUri = finalImage) }
                    registeredAccounts[normalizedEmail] = finalRecord
                    persistAccountRecord(finalRecord)
                }
                authRepository?.pushProfileUpdate(finalRecord)
            }
        }
    }

    fun updateProfileImage(profileImageUri: String) {
        val current = _userSession.value
        if (!current.isLoggedIn) return
        updateProfile(
            fullName = current.fullName,
            phoneNumber = current.phoneNumber,
            address = current.address,
            occupationOrBusiness = current.occupationOrBusiness,
            emergencyOrBankInfo = current.emergencyOrBankInfo,
            bio = current.bio,
            profileImageUri = profileImageUri
        )
    }

    private fun persistAccountRecord(account: RegisteredAccount) {
        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.saveAccount(
                    email = account.email,
                    fullName = account.fullName,
                    role = account.role.name,
                    setActive = true,
                    phoneNumber = account.phoneNumber,
                    address = account.address,
                    occupationOrBusiness = account.occupationOrBusiness,
                    emergencyOrBankInfo = account.emergencyOrBankInfo,
                    bio = account.bio,
                    profileImageUri = account.profileImageUri
                )
            }
        }
    }

    suspend fun resetPasswordDirect(email: String, newPassword: String): Result<String> {
        val authRepo = authRepository
            ?: return Result.failure(IllegalStateException("Layanan autentikasi belum siap."))
        return authRepo.resetPasswordDirect(email, newPassword)
    }

    fun getActivePendingApplication(email: String? = null): RentalApplication? {
        val targetEmail = (email ?: _userSession.value.email).trim().lowercase()
        if (targetEmail.isBlank() || targetEmail == "belum masuk akun") return null
        return _applications.value.firstOrNull { app ->
            isPendingApplicationStatus(app.status) &&
                app.email.trim().lowercase() == targetEmail
        }
    }

    fun hasPendingApplication(email: String? = null): Boolean {
        return getActivePendingApplication(email) != null
    }

    private fun shortUniqueSuffix(): String {
        return java.util.UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
    }

    fun signOut() {
        pendingRentKosId = null
        _activeRole.value = UserRole.NONE
        _userSession.value = UserSession()
        ioScope.launch(dbWriteDispatcher) {
            authRepository?.signOut()
            localRepository?.clearActiveAccountSessions()
        }
    }

    fun reconcileKosWithRoomUnits(
        kosList: List<Kos>,
        roomUnits: List<RoomUnitEntity>
    ): List<Kos> {
        if (roomUnits.isEmpty()) return kosList
        val unitsByKos = roomUnits.filter { !it.isDeleted }.groupBy { it.kosId }
        return kosList.map { kos ->
            val activeUnits = unitsByKos[kos.id]
            if (activeUnits.isNullOrEmpty()) {
                kos
            } else {
                val actualTotal = activeUnits.size.coerceAtLeast(1)
                val actualAvailable = activeUnits.count { !it.isOccupied }.coerceIn(0, actualTotal)
                kos.copy(
                    totalRooms = actualTotal,
                    availableRooms = actualAvailable,
                    category = "${kos.roomType} · $actualAvailable kamar"
                )
            }
        }
    }

    fun getKosById(kosId: Int): Kos {
        return _kosList.value.find { it.id == kosId } ?: _kosList.value.firstOrNull() ?: DummyData.kosList.first()
    }

    fun getInvoiceById(invoiceId: String?): Invoice {
        if (!invoiceId.isNullOrBlank()) {
            _invoices.value.find { it.invoiceId == invoiceId }?.let { return it }
        }
        return _invoices.value.firstOrNull { it.status != "Lunas" && it.status != "Dibatalkan" }
            ?: _invoices.value.firstOrNull()
            ?: DummyData.invoiceList.first()
    }

    fun toggleFavorite(kosId: Int) {
        var updatedKos: Kos? = null
        _kosList.update { list ->
            list.map { kos ->
                if (kos.id == kosId) {
                    kos.copy(isFavorite = !kos.isFavorite).also { updatedKos = it }
                } else {
                    kos
                }
            }
        }
        val target = updatedKos ?: return
        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.updateKosFavorite(target.id, target.isFavorite)
            }
        }
    }

    fun submitApplication(kosId: Int, form: ApplicationForm): Result<RentalApplication> {
        val cleanEmail = form.email.trim().lowercase()
        if (hasPendingApplication(cleanEmail) || hasPendingApplication()) {
            return Result.failure(
                IllegalStateException(
                    "Anda masih memiliki pengajuan sewa berstatus Pending. Tunggu keputusan pemilik sebelum mengajukan sewa lagi."
                )
            )
        }

        val kos = getKosById(kosId)
        val kosUnits = _roomUnits.value.filter { it.kosId == kos.id && !it.isDeleted }
        val freeUnit = kosUnits
            .filter { !it.isOccupied }
            .minByOrNull { it.roomNumber }
        if ((kosUnits.isNotEmpty() && freeUnit == null) || kos.availableRooms <= 0) {
            return Result.failure(
                IllegalStateException("Maaf, semua kamar di ${kos.name} sudah terisi.")
            )
        }

        val ym = DateTimeUtils.formatInvoiceYearMonth()
        var appId = "APP-$ym-${shortUniqueSuffix()}"
        while (_applications.value.any { it.id == appId }) {
            appId = "APP-$ym-${shortUniqueSuffix()}"
        }

        val prefix = when (kos.id) {
            1 -> "A"
            2 -> "B"
            3 -> "C"
            4 -> "D"
            else -> "K${kos.id.toString().takeLast(3)}"
        }
        val fallbackIndex = (kos.totalRooms - kos.availableRooms + 1).coerceIn(1, kos.totalRooms.coerceAtLeast(1))
        val roomNumber = freeUnit?.roomNumber ?: "$prefix-${fallbackIndex.toString().padStart(2, '0')}"
        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()

        val newApplication = RentalApplication(
            id = appId,
            kosId = kos.id,
            kosName = kos.name,
            roomNumber = roomNumber,
            monthlyPrice = kos.priceInt,
            fullName = form.fullName.trim(),
            phoneNumber = form.phoneNumber.trim(),
            email = cleanEmail,
            rentalDuration = form.rentalDuration,
            startDate = form.startDate,
            startDateIso = form.startDateIso,
            notes = form.notes.trim(),
            status = "Pending",
            invoiceId = "",
            submittedAt = nowTimestamp,
            ktpImageUri = form.ktpImageUri
        )

        val newNotif = NotificationItem(
            id = "NOTIF-$appId-SUBMIT",
            title = "Pengajuan sewa dikirim",
            description = "${kos.name} (Kamar $roomNumber · ${form.rentalDuration}, mulai ${form.startDate}) menunggu konfirmasi pemilik.",
            timestamp = nowTimestamp,
            type = "STATUS",
            statusBadge = "Pending",
            isPaid = false,
            recipientEmail = cleanEmail
        )

        _applications.update { listOf(newApplication) + it }
        _notifications.update { listOf(newNotif) + it }

        val currentSession = _userSession.value
        if (currentSession.isLoggedIn && currentSession.phoneNumber.isBlank() && form.phoneNumber.isNotBlank()) {
            updateProfile(
                fullName = currentSession.fullName,
                phoneNumber = form.phoneNumber,
                address = currentSession.address,
                occupationOrBusiness = currentSession.occupationOrBusiness,
                emergencyOrBankInfo = currentSession.emergencyOrBankInfo,
                bio = currentSession.bio
            )
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertApplication(newApplication.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                repo.upsertNotification(newNotif.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                triggerBackgroundSync()
            }
        }
        return Result.success(newApplication)
    }

    fun approveApplication(applicationId: String): Result<Unit> {
        val target = _applications.value.find { it.id == applicationId }
            ?: return Result.failure(IllegalStateException("Pengajuan tidak ditemukan."))
        if (target.status == "Disetujui") return Result.success(Unit)
        if (!isPendingApplicationStatus(target.status)) {
            return Result.failure(IllegalStateException("Pengajuan ini sudah berstatus ${target.status}."))
        }

        val kos = getKosById(target.kosId)
        val activeUnits = _roomUnits.value.filter { it.kosId == kos.id && !it.isDeleted }
        val requestedUnit = activeUnits.find { it.roomNumber.equals(target.roomNumber, ignoreCase = true) }
        val resolvedUnit = when {
            requestedUnit != null && !requestedUnit.isOccupied -> requestedUnit
            activeUnits.isNotEmpty() -> activeUnits.filter { !it.isOccupied }.minByOrNull { it.roomNumber }
            else -> null
        }

        if ((activeUnits.isNotEmpty() && resolvedUnit == null) || (activeUnits.isEmpty() && kos.availableRooms <= 0)) {
            return Result.failure(IllegalStateException("Tidak ada kamar kosong tersisa di ${kos.name}."))
        }

        val assignedRoomNumber = resolvedUnit?.roomNumber ?: target.roomNumber
        val months = parseDurationMonths(target.rentalDuration)
        val baseStartDate = DateTimeUtils.parseIsoDateOrToday(target.startDateIso)
        val cleanTenantEmail = target.email.trim().lowercase()
        val roomCode = assignedRoomNumber.replace("-", "")
        val appCode = target.id.removePrefix("APP-").replace("-", "")
        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()

        val generatedInvoices = (1..months).map { monthIdx ->
            val dueLocalDate = baseStartDate.plusMonths((monthIdx - 1).toLong())
            val dueFormatted = DateTimeUtils.formatShortDate(dueLocalDate)
            val monthYear = DateTimeUtils.formatShortMonthYear(dueLocalDate)
            val ym = DateTimeUtils.formatInvoiceYearMonth(dueLocalDate)
            val invoiceId = "INV-$ym-$roomCode-B${monthIdx.toString().padStart(2, '0')}-$appCode"

            Invoice(
                invoiceId = invoiceId,
                kosName = kos.name,
                roomNumber = assignedRoomNumber,
                period = "Bulan $monthIdx/$months · $monthYear",
                dueDate = dueFormatted,
                rentAmount = kos.priceInt,
                electricityFee = kos.electricityFee,
                waterFee = kos.waterFee,
                laundryFee = kos.laundryFee,
                totalAmount = kos.totalWithLaundry,
                status = "Belum dibayar",
                vaNumber = "8808 0123 4567 ${monthIdx.toString().padStart(2, '0')}99",
                kosId = kos.id,
                tenantName = target.fullName,
                tenantEmail = cleanTenantEmail,
                applicationId = target.id,
                monthIndex = monthIdx,
                durationMonths = months,
                dueDateEpochDay = dueLocalDate.toEpochDay()
            )
        }.filter { inv -> _invoices.value.none { it.invoiceId == inv.invoiceId } }

        val firstInvoice = generatedInvoices.firstOrNull()
        val firstInvoiceId = firstInvoice?.invoiceId ?: target.invoiceId

        val createdNotif = if (firstInvoice != null) {
            val remainderText = if (months > 1) {
                " beserta ${months - 1} tagihan bulan berikutnya sudah tersedia di tab Tagihan."
            } else {
                " siap dibayarkan melalui menu Tagihan."
            }
            NotificationItem(
                id = firstInvoice.invoiceId,
                title = "Pengajuan disetujui ($months tagihan bulanan)",
                description = "${kos.name} ($assignedRoomNumber): Bulan 1/$months (${formatRupiah(firstInvoice.totalAmount)}, jatuh tempo ${firstInvoice.dueDate})$remainderText",
                timestamp = nowTimestamp,
                type = "BILL",
                statusBadge = "Belum Bayar",
                isPaid = false,
                recipientEmail = cleanTenantEmail
            )
        } else {
            null
        }

        if (generatedInvoices.isNotEmpty()) {
            _invoices.update { generatedInvoices + it }
        }
        if (createdNotif != null) {
            _notifications.update { listOf(createdNotif) + it }
        }

        val updatedApp = target.copy(
            status = "Disetujui",
            roomNumber = assignedRoomNumber,
            invoiceId = firstInvoiceId
        )
        _applications.update { list ->
            list.map { app -> if (app.id == applicationId) updatedApp else app }
        }

        val now = System.currentTimeMillis()
        if (resolvedUnit != null) {
            val occupiedUnit = resolvedUnit.copy(
                isOccupied = true,
                tenantName = target.fullName.trim(),
                updatedAt = now
            )
            _roomUnits.update { units ->
                units.map { if (it.uuid == occupiedUnit.uuid) occupiedUnit else it }
            }
        }

        val occupiedForKos = if (activeUnits.isNotEmpty()) {
            _roomUnits.value.count { it.kosId == kos.id && !it.isDeleted && it.isOccupied }
        } else {
            (kos.totalRooms - kos.availableRooms + 1).coerceIn(1, kos.totalRooms.coerceAtLeast(1))
        }

        var updatedKos: Kos? = null
        _kosList.update { list ->
            list.map { k ->
                if (k.id == kos.id) {
                    val safeTotal = k.totalRooms.coerceAtLeast(occupiedForKos).coerceAtLeast(1)
                    val updatedAvail = (safeTotal - occupiedForKos).coerceIn(0, safeTotal)
                    k.copy(
                        totalRooms = safeTotal,
                        availableRooms = updatedAvail,
                        category = "${k.roomType} · $updatedAvail kamar"
                    ).also { updatedKos = it }
                } else {
                    k
                }
            }
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                if (generatedInvoices.isNotEmpty()) {
                    repo.upsertInvoices(generatedInvoices.map { it.toEntity(syncStatus = SyncStatus.PENDING_CREATE) })
                }
                createdNotif?.let { repo.upsertNotification(it.toEntity(syncStatus = SyncStatus.PENDING_CREATE)) }
                repo.upsertApplication(updatedApp.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                repo.assignOccupantToRoom(
                    kosId = target.kosId,
                    roomNumber = assignedRoomNumber,
                    tenantName = target.fullName
                )
                updatedKos?.let {
                    repo.upsertKos(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                triggerBackgroundSync()
            }
        }
        appContext?.let { ctx ->
            KostellaNotificationHelper.showApplicationStatusNotification(
                context = ctx,
                title = "Pengajuan Sewa Disetujui",
                message = "${kos.name} ($assignedRoomNumber) disetujui untuk ${target.fullName} · $months tagihan diterbitkan.",
                idKey = target.id
            )
        }
        return Result.success(Unit)
    }

    fun updateRoomOccupant(roomUnitUuid: String, isOccupied: Boolean, tenantName: String) {
        val currentRoom = _roomUnits.value.find { it.uuid == roomUnitUuid } ?: return
        val previousTenantName = currentRoom.tenantName.trim()
        val cleanName = if (isOccupied) tenantName.trim().ifBlank { "Penghuni ${currentRoom.roomNumber}" } else ""
        val updatedRoom = currentRoom.copy(
            isOccupied = isOccupied,
            tenantName = cleanName,
            updatedAt = System.currentTimeMillis()
        )
        _roomUnits.update { list ->
            list.map { if (it.uuid == roomUnitUuid) updatedRoom else it }
        }

        val occupiedForKos = _roomUnits.value.count { it.kosId == currentRoom.kosId && !it.isDeleted && it.isOccupied }
        var updatedKos: Kos? = null
        _kosList.update { list ->
            list.map { kos ->
                if (kos.id == currentRoom.kosId) {
                    val safeTotal = kos.totalRooms.coerceAtLeast(occupiedForKos).coerceAtLeast(1)
                    val newAvail = (safeTotal - occupiedForKos).coerceIn(0, safeTotal)
                    kos.copy(
                        totalRooms = safeTotal,
                        availableRooms = newAvail,
                        category = "${kos.roomType} · $newAvail kamar"
                    ).also { updatedKos = it }
                } else {
                    kos
                }
            }
        }

        val cancelledApps = if (!isOccupied) {
            _applications.value.filter { app ->
                app.kosId == currentRoom.kosId &&
                    app.status == "Disetujui" &&
                    (
                        app.roomNumber.equals(currentRoom.roomNumber, ignoreCase = true) ||
                            (previousTenantName.isNotBlank() &&
                                !previousTenantName.startsWith("Penghuni ") &&
                                app.fullName.equals(previousTenantName, ignoreCase = true))
                        )
            }.map { it.copy(status = "Dibatalkan") }
        } else {
            emptyList()
        }

        if (cancelledApps.isNotEmpty()) {
            val cancelledAppMap = cancelledApps.associateBy { it.id }
            _applications.update { list ->
                list.map { app -> cancelledAppMap[app.id] ?: app }
            }
        }

        val cancelledAppIds = cancelledApps.map { it.id }.toSet()
        val cancelledEmails = cancelledApps.map { it.email.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val cancelledInvoices = if (!isOccupied && (cancelledApps.isNotEmpty() || previousTenantName.isNotBlank())) {
            _invoices.value.filter { inv ->
                inv.kosId == currentRoom.kosId &&
                    inv.status != "Lunas" &&
                    inv.status != "Dibatalkan" &&
                    (
                        (inv.applicationId.isNotBlank() && inv.applicationId in cancelledAppIds) ||
                            (inv.roomNumber.equals(currentRoom.roomNumber, ignoreCase = true) &&
                                (
                                    cancelledEmails.isEmpty() ||
                                        inv.tenantEmail.trim().lowercase() in cancelledEmails ||
                                        (previousTenantName.isNotBlank() &&
                                            inv.tenantName.equals(previousTenantName, ignoreCase = true))
                                    ))
                        )
            }.map { it.copy(status = "Dibatalkan") }
        } else {
            emptyList()
        }

        if (cancelledInvoices.isNotEmpty()) {
            val cancelledInvMap = cancelledInvoices.associateBy { it.invoiceId }
            _invoices.update { list ->
                list.map { inv -> cancelledInvMap[inv.invoiceId] ?: inv }
            }
        }

        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()
        val cancelNotifs = cancelledApps.map { app ->
            NotificationItem(
                id = "NOTIF-${app.id}-CANCEL-${shortUniqueSuffix()}",
                title = "Hunian Dibatalkan",
                description = "${app.kosName} (Kamar ${currentRoom.roomNumber}) telah dikosongkan dan dibatalkan oleh pemilik.",
                timestamp = nowTimestamp,
                type = "STATUS",
                statusBadge = "Dibatalkan",
                isPaid = false,
                recipientEmail = app.email.trim().lowercase()
            )
        }
        if (cancelNotifs.isNotEmpty()) {
            _notifications.update { cancelNotifs + it }
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.updateRoomOccupant(roomUnitUuid, isOccupied, cleanName)
                updatedKos?.let {
                    repo.upsertKos(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                cancelledApps.forEach { app ->
                    repo.upsertApplication(app.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                if (cancelledInvoices.isNotEmpty()) {
                    repo.upsertInvoices(cancelledInvoices.map { it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE) })
                }
                cancelNotifs.forEach { notif ->
                    repo.upsertNotification(notif.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                }
                triggerBackgroundSync()
            }
        }
    }

    fun rejectApplication(applicationId: String) {
        var updatedApp: RentalApplication? = null
        _applications.update { list ->
            list.map { app ->
                if (app.id == applicationId) {
                    app.copy(status = "Ditolak").also { updatedApp = it }
                } else {
                    app
                }
            }
        }
        val target = updatedApp ?: return
        val rejectNotif = NotificationItem(
            id = "NOTIF-${target.id}-REJECTED",
            title = "Pengajuan sewa ditolak pemilik",
            description = "${target.kosName} (Kamar ${target.roomNumber}) tidak dapat disetujui saat ini.",
            timestamp = DateTimeUtils.formatCurrentTimestamp(),
            type = "STATUS",
            statusBadge = "Ditolak",
            isPaid = false,
            recipientEmail = target.email.trim().lowercase()
        )
        _notifications.update { listOf(rejectNotif) + it }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertApplication(target.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                repo.upsertNotification(rejectNotif.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                triggerBackgroundSync()
            }
        }
        appContext?.let { ctx ->
            KostellaNotificationHelper.showApplicationStatusNotification(
                context = ctx,
                title = "Status Pengajuan Sewa",
                message = "Pengajuan ${target.kosName} (${target.roomNumber}) ditolak oleh pemilik.",
                idKey = "${target.id}_REJECT"
            )
        }
    }

    fun cancelPendingApplicationByTenant(applicationId: String): Result<Unit> {
        val target = _applications.value.find { it.id == applicationId }
            ?: return Result.failure(IllegalStateException("Pengajuan sewa tidak ditemukan."))
        if (!isPendingApplicationStatus(target.status)) {
            return Result.failure(IllegalStateException("Hanya pengajuan berstatus Pending yang dapat dibatalkan."))
        }

        val updatedApp = target.copy(status = "Dibatalkan")
        _applications.update { list ->
            list.map { app -> if (app.id == applicationId) updatedApp else app }
        }

        val submitNotifId = "NOTIF-${target.id}-SUBMIT"
        var updatedSubmitNotif: NotificationItem? = null
        val cancelNotif = NotificationItem(
            id = "NOTIF-${target.id}-TENANT_CANCEL",
            title = "Pengajuan sewa dibatalkan",
            description = "${target.kosName} (Kamar ${target.roomNumber}) telah Anda batalkan.",
            timestamp = DateTimeUtils.formatCurrentTimestamp(),
            type = "STATUS",
            statusBadge = "Dibatalkan",
            isPaid = false,
            recipientEmail = target.email.trim().lowercase()
        )
        _notifications.update { list ->
            val mapped = list.map { notif ->
                if (notif.id == submitNotifId) {
                    notif.copy(statusBadge = "Dibatalkan").also { updatedSubmitNotif = it }
                } else {
                    notif
                }
            }
            if (mapped.any { it.id == cancelNotif.id }) {
                mapped
            } else {
                listOf(cancelNotif) + mapped
            }
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertApplication(updatedApp.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                updatedSubmitNotif?.let {
                    repo.upsertNotification(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                repo.upsertNotification(cancelNotif.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                triggerBackgroundSync()
            }
        }
        return Result.success(Unit)
    }

    fun addOrUpdateKos(
        editingId: Int?,
        name: String,
        address: String,
        roomType: String,
        priceInt: Int,
        electricityFee: Int,
        waterFee: Int,
        laundryFee: Int,
        availableRooms: Int,
        totalRooms: Int,
        distanceToCampus: String,
        facilities: List<String>,
        latitude: Double? = null,
        longitude: Double? = null,
        imageUri: String? = null
    ) {
        val safeTotal = totalRooms.coerceAtLeast(availableRooms).coerceAtLeast(1)
        val safeAvail = availableRooms.coerceIn(0, safeTotal)
        val formattedPrice = "${formatRupiah(priceInt)} /bulan"
        val categoryLabel = "$roomType · $safeAvail kamar"

        if (editingId == null) {
            val maxLocal = maxOf(highestKosId, _kosList.value.maxOfOrNull { it.id } ?: 0)
            val timeBasedId = ((System.currentTimeMillis() / 100L) % 900_000_000L).toInt() +
                kotlin.random.Random.nextInt(10_000, 99_999)
            var newId = maxOf(maxLocal + 1, timeBasedId)
            while (_kosList.value.any { it.id == newId }) {
                newId++
            }
            highestKosId = maxOf(highestKosId, newId)
            val imageKey = when ((newId - 1).mod(4)) {
                0 -> "kos1"
                1 -> "kos2"
                2 -> "kos3"
                else -> "kos4"
            }
            val newKos = Kos(
                id = newId,
                name = name.trim(),
                category = categoryLabel,
                address = address.trim(),
                price = formattedPrice,
                rating = 5.0,
                reviewCount = 1,
                distanceToCampus = distanceToCampus.trim().ifBlank { "1,0 km ke UGM" },
                facilities = facilities.ifEmpty { listOf("AC", "Wi-Fi") },
                imageRes = imageKey,
                imageUri = imageUri.orEmpty(),
                priceInt = priceInt,
                electricityFee = electricityFee,
                waterFee = waterFee,
                laundryFee = laundryFee,
                availableRooms = safeAvail,
                totalRooms = safeTotal,
                roomType = roomType,
                latitude = latitude ?: -7.7689,
                longitude = longitude ?: 110.3765
            )
            _kosList.update { listOf(newKos) + it }
            localRepository?.let { repo ->
                ioScope.launch(dbWriteDispatcher) {
                    val actualAvail = repo.replaceRoomUnitsForKos(newKos.id, safeTotal, safeAvail)
                    val syncedKos = newKos.copy(
                        availableRooms = actualAvail,
                        category = "$roomType · $actualAvail kamar"
                    )
                    if (actualAvail != newKos.availableRooms) {
                        _kosList.update { items -> items.map { if (it.id == syncedKos.id) syncedKos else it } }
                    }
                    repo.upsertKos(syncedKos.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                    triggerBackgroundSync()
                }
            }
        } else {
            var updatedKos: Kos? = null
            _kosList.update { list ->
                list.map { existing ->
                    if (existing.id == editingId) {
                        existing.copy(
                            name = name.trim(),
                            category = categoryLabel,
                            address = address.trim(),
                            price = formattedPrice,
                            distanceToCampus = distanceToCampus.trim().ifBlank { existing.distanceToCampus },
                            facilities = facilities.ifEmpty { existing.facilities },
                            imageUri = imageUri ?: existing.imageUri,
                            priceInt = priceInt,
                            electricityFee = electricityFee,
                            waterFee = waterFee,
                            laundryFee = laundryFee,
                            availableRooms = safeAvail,
                            totalRooms = safeTotal,
                            roomType = roomType,
                            latitude = latitude ?: existing.latitude,
                            longitude = longitude ?: existing.longitude
                        ).also { updatedKos = it }
                    } else {
                        existing
                    }
                }
            }
            val target = updatedKos ?: return
            localRepository?.let { repo ->
                ioScope.launch(dbWriteDispatcher) {
                    val actualAvail = repo.replaceRoomUnitsForKos(target.id, safeTotal, safeAvail)
                    val syncedKos = target.copy(
                        availableRooms = actualAvail,
                        category = "$roomType · $actualAvail kamar"
                    )
                    if (actualAvail != target.availableRooms) {
                        _kosList.update { items -> items.map { if (it.id == syncedKos.id) syncedKos else it } }
                    }
                    repo.upsertKos(syncedKos.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                    triggerBackgroundSync()
                }
            }
        }
    }

    fun deleteKos(kosId: Int) {
        _kosList.update { list -> list.filterNot { it.id == kosId } }
        val affectedApps = _applications.value.filter {
            it.kosId == kosId && (it.status == "Disetujui" || isPendingApplicationStatus(it.status))
        }.map { it.copy(status = "Dibatalkan") }
        if (affectedApps.isNotEmpty()) {
            val map = affectedApps.associateBy { it.id }
            _applications.update { list -> list.map { map[it.id] ?: it } }
        }
        val affectedInvoices = _invoices.value.filter {
            it.kosId == kosId && it.status != "Lunas" && it.status != "Dibatalkan"
        }.map { it.copy(status = "Dibatalkan") }
        if (affectedInvoices.isNotEmpty()) {
            val map = affectedInvoices.associateBy { it.invoiceId }
            _invoices.update { list -> list.map { map[it.invoiceId] ?: it } }
        }
        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.softDeleteKos(kosId)
                affectedApps.forEach { repo.upsertApplication(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE)) }
                if (affectedInvoices.isNotEmpty()) {
                    repo.upsertInvoices(affectedInvoices.map { it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE) })
                }
                triggerBackgroundSync()
            }
        }
    }

    fun createOwnerInvoice(
        kosId: Int,
        tenantName: String,
        roomNumber: String,
        period: String,
        dueDate: String,
        rentAmount: Int,
        electricityFee: Int,
        waterFee: Int,
        laundryFee: Int
    ): Invoice {
        val kos = getKosById(kosId)
        val ym = DateTimeUtils.formatInvoiceYearMonth()
        val roomCode = roomNumber.trim().uppercase().replace("-", "").ifBlank { "A01" }
        var invoiceId = "INV-$ym-$roomCode-${shortUniqueSuffix()}"
        while (_invoices.value.any { it.invoiceId == invoiceId }) {
            invoiceId = "INV-$ym-$roomCode-${shortUniqueSuffix()}"
        }
        val vaSuffix = kotlin.random.Random.nextInt(10, 99)
        val total = rentAmount + electricityFee + waterFee + laundryFee
        val cleanTenantName = tenantName.trim().ifBlank { "Penghuni Kos" }
        val matchedApp = _applications.value.firstOrNull {
            it.kosId == kosId && it.status == "Disetujui" && it.fullName.equals(cleanTenantName, ignoreCase = true)
        } ?: _applications.value.firstOrNull {
            it.kosId == kosId && it.fullName.equals(cleanTenantName, ignoreCase = true)
        } ?: _applications.value.firstOrNull {
            it.fullName.equals(cleanTenantName, ignoreCase = true)
        }
        val matchedAccountEmail = matchedApp?.email
            ?: registeredAccounts.values.firstOrNull {
                it.role == UserRole.TENANT && it.fullName.equals(cleanTenantName, ignoreCase = true)
            }?.email.orEmpty()
        val today = DateTimeUtils.today()
        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()

        val newInvoice = Invoice(
            invoiceId = invoiceId,
            kosName = kos.name,
            roomNumber = roomNumber.trim().ifBlank { "A-01" },
            period = period.trim().ifBlank { DateTimeUtils.formatMonthYear(today) },
            dueDate = dueDate.trim().ifBlank { DateTimeUtils.formatShortDate(today) },
            rentAmount = rentAmount,
            electricityFee = electricityFee,
            waterFee = waterFee,
            laundryFee = laundryFee,
            totalAmount = total,
            status = "Belum dibayar",
            vaNumber = "8808 0123 4567 90$vaSuffix",
            kosId = kos.id,
            tenantName = cleanTenantName,
            tenantEmail = matchedAccountEmail.trim().lowercase(),
            applicationId = matchedApp?.id.orEmpty(),
            monthIndex = 1,
            durationMonths = 1,
            dueDateEpochDay = today.toEpochDay()
        )

        val newNotif = NotificationItem(
            id = invoiceId,
            title = "Tagihan baru diterbitkan",
            description = "$invoiceId (${kos.name}, ${newInvoice.roomNumber}) · ${formatRupiah(total)} jatuh tempo ${newInvoice.dueDate}",
            timestamp = nowTimestamp,
            type = "BILL",
            statusBadge = "Belum Bayar",
            isPaid = false,
            recipientEmail = matchedAccountEmail.trim().lowercase()
        )

        _invoices.update { listOf(newInvoice) + it }
        _notifications.update { listOf(newNotif) + it }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertInvoice(newInvoice.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                repo.upsertNotification(newNotif.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                triggerBackgroundSync()
            }
        }
        appContext?.let { ctx ->
            KostellaNotificationHelper.showBillingNotification(
                context = ctx,
                title = "Tagihan Baru · ${kos.name}",
                message = "$invoiceId (${newInvoice.roomNumber}) sebesar ${formatRupiah(total)} jatuh tempo ${newInvoice.dueDate}.",
                idKey = invoiceId
            )
        }
        return newInvoice
    }

    fun submitInvoicePayment(invoiceId: String, paymentMethod: String, paymentProofUri: String = "") {
        val targetInvoice = _invoices.value.find { it.invoiceId == invoiceId } ?: return
        if (targetInvoice.status == "Lunas" ||
            targetInvoice.status == "Menunggu Verifikasi" ||
            targetInvoice.status == "Dibatalkan"
        ) {
            return
        }

        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()
        val resolvedProof = paymentProofUri.ifBlank { targetInvoice.paymentProofUri }
        val submittedInvoice = targetInvoice.copy(
            status = "Menunggu Verifikasi",
            paymentProofUri = resolvedProof
        )
        _invoices.update { list ->
            list.map { inv -> if (inv.invoiceId == invoiceId) submittedInvoice else inv }
        }

        val submitNotification = NotificationItem(
            id = "$invoiceId-VERIFY-${shortUniqueSuffix()}",
            title = "Bukti pembayaran dikirim",
            description = "$invoiceId (${targetInvoice.kosName}) - ${formatRupiah(targetInvoice.totalAmount)} via $paymentMethod menunggu verifikasi pemilik.",
            timestamp = nowTimestamp,
            type = "PAYMENT",
            statusBadge = "Menunggu Verifikasi",
            isPaid = false,
            recipientEmail = targetInvoice.tenantEmail
        )

        val updatedNotifications = mutableListOf<NotificationItem>()
        _notifications.update { list ->
            val mapped = list.map { notif ->
                if (notif.id == invoiceId && !notif.isPaid) {
                    notif.copy(statusBadge = "Menunggu Verifikasi").also { updatedNotifications += it }
                } else {
                    notif
                }
            }
            listOf(submitNotification) + mapped
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertInvoice(submittedInvoice.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                repo.upsertNotification(submitNotification.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                updatedNotifications.forEach {
                    repo.upsertNotification(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                triggerBackgroundSync()
            }
        }
        appContext?.let { ctx ->
            KostellaNotificationHelper.showBillingNotification(
                context = ctx,
                title = "Menunggu Verifikasi Pemilik",
                message = "$invoiceId (${targetInvoice.kosName}) sudah dikirim dan menunggu konfirmasi pemilik.",
                idKey = "$invoiceId-VERIFY"
            )
        }
    }

    fun verifyInvoicePaidByOwner(invoiceId: String) {
        val targetInvoice = _invoices.value.find { it.invoiceId == invoiceId } ?: return
        if (targetInvoice.status == "Lunas" || targetInvoice.status == "Dibatalkan") return

        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()
        val paidInvoice = targetInvoice.copy(status = "Lunas")
        _invoices.update { list ->
            list.map { inv -> if (inv.invoiceId == invoiceId) paidInvoice else inv }
        }

        val paidNotification = NotificationItem(
            id = "$invoiceId-PAID-${shortUniqueSuffix()}",
            title = "Pembayaran ${targetInvoice.period} lunas",
            description = "$invoiceId (${targetInvoice.kosName}) - ${formatRupiah(targetInvoice.totalAmount)} telah diverifikasi lunas oleh pemilik.",
            timestamp = nowTimestamp,
            type = "PAYMENT",
            statusBadge = "Lunas",
            isPaid = true,
            recipientEmail = targetInvoice.tenantEmail
        )

        val updatedNotifications = mutableListOf<NotificationItem>()
        _notifications.update { list ->
            val mapped = list.map { notif ->
                if ((notif.id == invoiceId || notif.id.startsWith("$invoiceId-VERIFY")) && !notif.isPaid) {
                    notif.copy(statusBadge = "Lunas", isPaid = true).also { updatedNotifications += it }
                } else {
                    notif
                }
            }
            listOf(paidNotification) + mapped
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertInvoice(paidInvoice.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                repo.upsertNotification(paidNotification.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                updatedNotifications.forEach {
                    repo.upsertNotification(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                triggerBackgroundSync()
            }
        }
        appContext?.let { ctx ->
            KostellaNotificationHelper.showBillingNotification(
                context = ctx,
                title = "Pembayaran Dikonfirmasi Lunas",
                message = "$invoiceId (${targetInvoice.kosName}) telah diverifikasi lunas oleh pemilik.",
                idKey = "$invoiceId-PAID"
            )
        }
    }

    fun getPendingSyncCountOnce(): Int = _pendingSyncCount.value

    fun triggerBackgroundSync() {
        if (syncMutex.isLocked) {
            resyncRequestedDuringSync = true
            return
        }
        val ctx = appContext
        if (ctx != null) {
            SyncScheduler.enqueueImmediateSync(ctx)
        } else {
            ioScope.launch {
                syncNow()
            }
        }
    }

    fun requestManualSync() {
        val ctx = appContext
        val online = if (ctx != null) NetworkMonitor.refreshNow(ctx) else NetworkMonitor.isOnline.value
        _syncState.update { it.copy(isOnline = online) }
        if (!online) {
            if (ctx != null) {
                SyncScheduler.enqueueImmediateSync(ctx)
            }
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    lastError = "Perangkat sedang offline. Perubahan akan otomatis disinkronkan saat koneksi kembali."
                )
            }
            return
        }
        ioScope.launch {
            val pendingBefore = _pendingSyncCount.value
            val result = syncNow()
            if (result.isSuccess && ctx != null) {
                if (_syncState.value.workState == WorkInfo.State.ENQUEUED) {
                    SyncScheduler.cancelPendingImmediateSync(ctx)
                }
                if (pendingBefore > 0) {
                    KostellaNotificationHelper.showSyncCompletedNotification(ctx, pendingBefore)
                }
            }
        }
    }

    private fun refreshPublicCatalogFromRemote() {
        val repo = localRepository ?: return
        val remote = remoteDataSource ?: return
        if (!remote.isAvailable) return
        if (appContext?.let { NetworkMonitor.refreshNow(it) } == false) return
        ioScope.launch {
            remote.fetchAllKos().onSuccess { remoteKos ->
                repo.mergeRemoteKos(remoteKos.map { it.toLocalEntity() })
            }
            remote.fetchRoomUnits().onSuccess { remoteUnits ->
                repo.mergeRemoteRoomUnits(remoteUnits.map { it.toLocalEntity() })
            }
        }
    }

    suspend fun syncNow(): Result<Unit> {
        val result = syncMutex.withLock {
            val repo = localRepository ?: return@withLock Result.success(Unit)
            val remote = remoteDataSource
        val online = appContext?.let { NetworkMonitor.refreshNow(it) } ?: NetworkMonitor.isOnline.value
        _syncState.update { it.copy(isOnline = online) }

        if (!online) {
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    isSupabaseConfigured = SupabaseConfig.isConfigured
                )
            }
            return@withLock Result.failure(java.net.UnknownHostException("Perangkat offline"))
        }

        if (remote == null || !remote.isAvailable) {
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    isSupabaseConfigured = SupabaseConfig.isConfigured,
                    lastError = null
                )
            }
            return@withLock Result.success(Unit)
        }

        _syncState.update { it.copy(isSyncing = true, lastError = null) }
        val userId = remote.currentUserId()
        var firstError: Throwable? = null

        try {
            if (userId != null) {
                authRepository?.ensureProfileRowExists(_userSession.value.role)
                val isOwnerRole = _userSession.value.role == UserRole.OWNER

                repo.getPendingSyncKos().forEach { kosEntity ->
                    if (!isOwnerRole) {
                        repo.markKosSynced(kosEntity.id)
                    } else {
                        val resolvedImageUrl = uploadPendingImageIfLocal(
                            currentUri = kosEntity.imageUri,
                            folder = "kos",
                            fileKey = "kos_${kosEntity.id}"
                        ) { uploadedUrl ->
                            repo.upsertKos(kosEntity.copy(imageUri = uploadedUrl))
                        }

                        val pushResult = if (kosEntity.isDeleted) {
                            remote.softDeleteKos(kosEntity.id, kosEntity.updatedAt)
                        } else {
                            remote.upsertKos(kosEntity.copy(imageUri = resolvedImageUrl).toRemoteDto(ownerId = userId))
                        }
                        pushResult.onSuccess {
                            repo.markKosSynced(kosEntity.id)
                        }.onFailure { if (firstError == null) firstError = it }
                    }
                }

                val pendingUnits = repo.getPendingSyncRoomUnits()
                if (pendingUnits.isNotEmpty()) {
                    val touchedKosIds = pendingUnits.map { it.kosId }.distinct()
                    val unitsToUpload = (pendingUnits + touchedKosIds.flatMap { repo.getRoomUnitsByKosOnce(it) })
                        .associateBy { it.uuid }
                        .values
                        .toList()
                    remote.upsertRoomUnits(unitsToUpload.map { it.toRemoteDto() })
                        .onSuccess {
                            pendingUnits.forEach { repo.markRoomUnitSynced(it.uuid) }
                        }
                        .onFailure { if (firstError == null) firstError = it }
                }

                val tenantUserIdForWrite = if (_userSession.value.role == UserRole.TENANT) userId else null
                repo.getPendingSyncApplications().forEach { appEntity ->
                    val resolvedKtp = uploadPendingImageIfLocal(
                        currentUri = appEntity.ktpImageUri,
                        folder = "ktp",
                        fileKey = appEntity.id
                    ) { uploadedUrl ->
                        repo.upsertApplication(appEntity.copy(ktpImageUri = uploadedUrl))
                    }
                    remote.upsertApplication(
                        appEntity.copy(ktpImageUri = resolvedKtp).toRemoteDto(tenantUserId = tenantUserIdForWrite)
                    )
                        .onSuccess { repo.markApplicationSynced(appEntity.id) }
                        .onFailure { if (firstError == null) firstError = it }
                }

                repo.getPendingSyncInvoices().forEach { invEntity ->
                    val resolvedProof = uploadPendingImageIfLocal(
                        currentUri = invEntity.paymentProofUri,
                        folder = "payments",
                        fileKey = invEntity.invoiceId
                    ) { uploadedUrl ->
                        repo.upsertInvoice(invEntity.copy(paymentProofUri = uploadedUrl))
                    }
                    remote.upsertInvoice(
                        invEntity.copy(paymentProofUri = resolvedProof).toRemoteDto(tenantUserId = tenantUserIdForWrite)
                    )
                        .onSuccess { repo.markInvoiceSynced(invEntity.invoiceId) }
                        .onFailure { if (firstError == null) firstError = it }
                }

                repo.getPendingSyncNotifications().forEach { notifEntity ->
                    remote.upsertNotification(notifEntity.toRemoteDto())
                        .onSuccess { repo.markNotificationSynced(notifEntity.id) }
                        .onFailure { if (firstError == null) firstError = it }
                }
            } else if (_userSession.value.isLoggedIn) {
                firstError = IllegalStateException("Sesi login server belum aktif. Silakan keluar lalu masuk ulang dengan email & kata sandi.")
            }

            coroutineScope {
                val kosDeferred = async { remote.fetchAllKos() }
                val unitsDeferred = async { remote.fetchRoomUnits() }
                val appsDeferred = if (userId != null) async { remote.fetchApplications() } else null
                val invoicesDeferred = if (userId != null) async { remote.fetchInvoices() } else null
                val notifsDeferred = if (userId != null) async { remote.fetchNotifications() } else null

                kosDeferred.await()
                    .onSuccess { list -> repo.mergeRemoteKos(list.map { it.toLocalEntity() }) }
                    .onFailure { if (firstError == null) firstError = it }

                unitsDeferred.await()
                    .onSuccess { list -> repo.mergeRemoteRoomUnits(list.map { it.toLocalEntity() }) }
                    .onFailure { if (firstError == null) firstError = it }

                if (userId != null) {
                    val prevApprovedIds = _applications.value
                        .filter { it.status == "Disetujui" }
                        .map { it.id }
                        .toSet()
                    val prevInvoiceIds = _invoices.value.map { it.invoiceId }.toSet()

                    appsDeferred?.await()
                        ?.onSuccess { list ->
                            val entities = list.map { it.toLocalEntity() }
                            repo.mergeRemoteApplications(entities)
                            val activeEmail = _userSession.value.email.trim().lowercase()
                            entities.filter {
                                it.status == "Disetujui" &&
                                    it.id !in prevApprovedIds &&
                                    (activeEmail.isBlank() || it.email.equals(activeEmail, ignoreCase = true))
                            }.forEach { newlyApproved ->
                                appContext?.let { ctx ->
                                    KostellaNotificationHelper.showApplicationStatusNotification(
                                        context = ctx,
                                        title = "Pengajuan Disetujui",
                                        message = "${newlyApproved.kosName} (${newlyApproved.roomNumber}) telah disetujui pemilik.",
                                        idKey = newlyApproved.id
                                    )
                                }
                            }
                        }
                        ?.onFailure { if (firstError == null) firstError = it }

                    invoicesDeferred?.await()
                        ?.onSuccess { list ->
                            val entities = list.map { it.toLocalEntity() }
                            repo.mergeRemoteInvoices(entities)
                            val activeEmail = _userSession.value.email.trim().lowercase()
                            entities.filter {
                                it.status != "Lunas" &&
                                    it.status != "Dibatalkan" &&
                                    it.invoiceId !in prevInvoiceIds &&
                                    (activeEmail.isBlank() || it.tenantEmail.equals(activeEmail, ignoreCase = true))
                            }.forEach { newBill ->
                                appContext?.let { ctx ->
                                    KostellaNotificationHelper.showBillingNotification(
                                        context = ctx,
                                        title = "Tagihan Baru · ${newBill.kosName}",
                                        message = "${newBill.invoiceId} (${newBill.period}) jatuh tempo ${newBill.dueDate}.",
                                        idKey = newBill.invoiceId
                                    )
                                }
                            }
                        }
                        ?.onFailure { if (firstError == null) firstError = it }

                    notifsDeferred?.await()
                        ?.onSuccess { list -> repo.mergeRemoteNotifications(list.map { it.toLocalEntity() }) }
                        ?.onFailure { if (firstError == null) firstError = it }
                }
            }

            val now = System.currentTimeMillis()
            if (firstError == null) {
                sessionPreferences?.updateLastSyncTimestamp(now)
                _syncState.update {
                    it.copy(
                        isSyncing = false,
                        isSupabaseConfigured = true,
                        lastSyncedAtLabel = DateTimeUtils.formatCurrentTimestamp(),
                        lastError = null
                    )
                }
                Result.success(Unit)
            } else {
                _syncState.update {
                    it.copy(
                        isSyncing = false,
                        isSupabaseConfigured = true,
                        lastError = firstError?.toUserFriendlyMessage()
                    )
                }
                Result.failure(firstError!!)
            }
        } catch (c: CancellationException) {
            _syncState.update { it.copy(isSyncing = false) }
            throw c
        } catch (t: Throwable) {
            _syncState.update {
                it.copy(
                    isSyncing = false,
                    lastError = t.toUserFriendlyMessage()
                )
            }
            Result.failure(t)
        }
        }
        if (resyncRequestedDuringSync) {
            resyncRequestedDuringSync = false
            triggerBackgroundSync()
        }
        return result
    }

    private suspend inline fun uploadPendingImageIfLocal(
        currentUri: String,
        folder: String,
        fileKey: String,
        crossinline onUploaded: suspend (String) -> Unit
    ): String {
        if (!currentUri.startsWith("/")) return currentUri
        val uploadedUrl = ImageRepository.uploadLocalFileToSupabase(
            localPath = currentUri,
            folder = folder,
            fileKey = fileKey
        ) ?: return currentUri
        onUploaded(uploadedUrl)
        return uploadedUrl
    }
}
