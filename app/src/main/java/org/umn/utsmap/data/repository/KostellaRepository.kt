package org.umn.utsmap.data.repository

import android.content.Context
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
import org.umn.utsmap.util.DateTimeUtils

enum class UserRole {
    NONE,
    TENANT,
    OWNER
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
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val lastSyncedAtLabel: String = "",
    val lastError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
object KostellaRepository {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbWriteDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val syncMutex = Mutex()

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

    private val _syncState = MutableStateFlow(SyncUiState(isSupabaseConfigured = SupabaseConfig.isConfigured))
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _gpsState = MutableStateFlow<GpsUiState>(GpsUiState.Idle)
    val gpsState: StateFlow<GpsUiState> = _gpsState.asStateFlow()

    @Volatile
    private var locationUpdatesJob: Job? = null

    @Synchronized
    fun attachContainer(container: AppContainer) {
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
    }

    @Synchronized
    fun attachLocalRepository(repo: KostellaLocalRepository) {
        if (localRepository != null) return
        localRepository = repo

        ioScope.launch(dbWriteDispatcher) {
            repo.seedInitialDataIfNeeded()
            repo.getAllAccountsOnce().forEach { account ->
                val role = if (account.role == UserRole.OWNER.name) UserRole.OWNER else UserRole.TENANT
                registeredAccounts[account.email.lowercase()] = RegisteredAccount(
                    email = account.email,
                    fullName = account.fullName,
                    role = role,
                    phoneNumber = account.phoneNumber,
                    address = account.address,
                    occupationOrBusiness = account.occupationOrBusiness,
                    emergencyOrBankInfo = account.emergencyOrBankInfo,
                    bio = account.bio,
                    profileImageUri = account.profileImageUri
                )
            }

            restorePersistedSession(repo)
            observeSupabaseSessionStatus(repo)
            refreshPublicCatalogFromRemote()

            ioScope.launch {
                repo.allKos.collect { entities ->
                    _kosList.value = entities.map { it.toDomain() }
                }
            }
            ioScope.launch {
                repo.allRoomUnits.collect { units ->
                    _roomUnits.value = units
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
                        val role = if (acc.role == UserRole.OWNER.name) UserRole.OWNER else UserRole.TENANT
                        registeredAccounts[acc.email.lowercase()] = RegisteredAccount(
                            email = acc.email,
                            fullName = acc.fullName,
                            role = role,
                            phoneNumber = acc.phoneNumber,
                            address = acc.address,
                            occupationOrBusiness = acc.occupationOrBusiness,
                            emergencyOrBankInfo = acc.emergencyOrBankInfo,
                            bio = acc.bio,
                            profileImageUri = acc.profileImageUri
                        )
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
                val role = if (activeLocal.role == UserRole.OWNER.name) UserRole.OWNER else UserRole.TENANT
                _activeRole.value = role
                _userSession.value = UserSession(
                    isLoggedIn = true,
                    isGuest = false,
                    userId = prefsSnapshot?.userId.orEmpty(),
                    fullName = activeLocal.fullName,
                    email = activeLocal.email,
                    phoneNumber = activeLocal.phoneNumber,
                    address = activeLocal.address,
                    occupationOrBusiness = activeLocal.occupationOrBusiness,
                    emergencyOrBankInfo = activeLocal.emergencyOrBankInfo,
                    bio = activeLocal.bio,
                    profileImageUri = activeLocal.profileImageUri,
                    role = role
                )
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
                            val restored = auth.fetchAccountFromAuthenticatedUser(user)
                            if (restored != null) {
                                val (userId, account) = restored
                                registeredAccounts[account.email.lowercase()] = account
                                _activeRole.value = account.role
                                _userSession.value = UserSession(
                                    isLoggedIn = true,
                                    isGuest = false,
                                    userId = userId,
                                    fullName = account.fullName,
                                    email = account.email,
                                    phoneNumber = account.phoneNumber,
                                    address = account.address,
                                    occupationOrBusiness = account.occupationOrBusiness,
                                    emergencyOrBankInfo = account.emergencyOrBankInfo,
                                    bio = account.bio,
                                    profileImageUri = account.profileImageUri,
                                    role = account.role
                                )
                                persistAccountRecord(account)
                                triggerBackgroundSync()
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
        val authRepo = authRepository
        if (authRepo != null) {
            return when (val outcome = authRepo.signIn(normalizedEmail, password, role, cached)) {
                is AuthOutcome.Success -> {
                    val account = outcome.account
                    registeredAccounts[normalizedEmail] = account
                    _activeRole.value = account.role
                    _userSession.value = UserSession(
                        isLoggedIn = true,
                        isGuest = false,
                        userId = outcome.userId,
                        fullName = account.fullName,
                        email = account.email,
                        phoneNumber = account.phoneNumber,
                        address = account.address,
                        occupationOrBusiness = account.occupationOrBusiness,
                        emergencyOrBankInfo = account.emergencyOrBankInfo,
                        bio = account.bio,
                        profileImageUri = account.profileImageUri,
                        role = account.role
                    )
                    persistAccountRecord(account)
                    triggerBackgroundSync()
                    outcome
                }
                is AuthOutcome.RequiresEmailConfirmation,
                is AuthOutcome.Error -> outcome
            }
        }
        return AuthOutcome.Error("Layanan autentikasi belum siap.")
    }

    suspend fun registerWithRole(
        email: String,
        password: String,
        fullName: String,
        role: UserRole
    ): AuthOutcome {
        val normalizedEmail = email.trim().lowercase()
        val cached = registeredAccounts[normalizedEmail]
        val authRepo = authRepository
        if (authRepo != null) {
            return when (val outcome = authRepo.register(normalizedEmail, password, fullName, role, cached)) {
                is AuthOutcome.Success -> {
                    val account = outcome.account
                    registeredAccounts[normalizedEmail] = account
                    _activeRole.value = account.role
                    _userSession.value = UserSession(
                        isLoggedIn = true,
                        isGuest = false,
                        userId = outcome.userId,
                        fullName = account.fullName,
                        email = account.email,
                        phoneNumber = account.phoneNumber,
                        address = account.address,
                        occupationOrBusiness = account.occupationOrBusiness,
                        emergencyOrBankInfo = account.emergencyOrBankInfo,
                        bio = account.bio,
                        profileImageUri = account.profileImageUri,
                        role = account.role
                    )
                    persistAccountRecord(account)
                    triggerBackgroundSync()
                    outcome
                }
                is AuthOutcome.RequiresEmailConfirmation,
                is AuthOutcome.Error -> outcome
            }
        }
        return AuthOutcome.Error("Layanan pendaftaran belum siap.")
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

    fun signOut() {
        pendingRentKosId = null
        _activeRole.value = UserRole.NONE
        _userSession.value = UserSession()
        ioScope.launch(dbWriteDispatcher) {
            authRepository?.signOut()
            localRepository?.clearActiveAccountSessions()
        }
    }

    fun getKosById(kosId: Int): Kos {
        return _kosList.value.find { it.id == kosId } ?: _kosList.value.firstOrNull() ?: DummyData.kosList.first()
    }

    fun getInvoiceById(invoiceId: String?): Invoice {
        if (!invoiceId.isNullOrBlank()) {
            _invoices.value.find { it.invoiceId == invoiceId }?.let { return it }
        }
        return _invoices.value.firstOrNull { it.status != "Lunas" }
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

    fun submitApplication(kosId: Int, form: ApplicationForm): RentalApplication {
        val kos = getKosById(kosId)
        var nextSeq = _applications.value.size + 1
        val ym = DateTimeUtils.formatInvoiceYearMonth()
        var appId = "APP-$ym-${nextSeq.toString().padStart(3, '0')}"
        while (_applications.value.any { it.id == appId }) {
            nextSeq++
            appId = "APP-$ym-${nextSeq.toString().padStart(3, '0')}"
        }
        val roomNumber = when (kos.id) {
            1 -> "A-${(7 + nextSeq).toString().padStart(2, '0')}"
            2 -> "B-${nextSeq.toString().padStart(2, '0')}"
            3 -> "C-${nextSeq.toString().padStart(2, '0')}"
            else -> "D-${nextSeq.toString().padStart(2, '0')}"
        }
        val cleanEmail = form.email.trim().lowercase()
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
            status = "Menunggu ACC",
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
            statusBadge = "Menunggu ACC",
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
        return newApplication
    }

    fun approveApplication(applicationId: String) {
        val target = _applications.value.find { it.id == applicationId } ?: return
        if (target.status == "Disetujui") return

        val kos = getKosById(target.kosId)
        val months = parseDurationMonths(target.rentalDuration)
        val baseStartDate = DateTimeUtils.parseIsoDateOrToday(target.startDateIso)
        val cleanTenantEmail = target.email.trim().lowercase()
        val roomCode = target.roomNumber.replace("-", "")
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
                roomNumber = target.roomNumber,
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
                description = "${kos.name} (${target.roomNumber}): Bulan 1/$months (${formatRupiah(firstInvoice.totalAmount)}, jatuh tempo ${firstInvoice.dueDate})$remainderText",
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

        val updatedApp = target.copy(status = "Disetujui", invoiceId = firstInvoiceId)
        _applications.update { list ->
            list.map { app -> if (app.id == applicationId) updatedApp else app }
        }

        var updatedKos: Kos? = null
        _kosList.update { list ->
            list.map { k ->
                if (k.id == kos.id && k.availableRooms > 0) {
                    val updatedAvail = k.availableRooms - 1
                    k.copy(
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
                    roomNumber = target.roomNumber,
                    tenantName = target.fullName
                )
                updatedKos?.let {
                    repo.upsertKos(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                }
                triggerBackgroundSync()
            }
        }
    }

    fun updateRoomOccupant(roomUnitUuid: String, isOccupied: Boolean, tenantName: String) {
        val currentRoom = _roomUnits.value.find { it.uuid == roomUnitUuid } ?: return
        val cleanName = if (isOccupied) tenantName.trim().ifBlank { "Penghuni ${currentRoom.roomNumber}" } else ""
        val updatedRoom = currentRoom.copy(
            isOccupied = isOccupied,
            tenantName = cleanName,
            updatedAt = System.currentTimeMillis()
        )
        _roomUnits.update { list ->
            list.map { if (it.uuid == roomUnitUuid) updatedRoom else it }
        }

        val occupiedForKos = _roomUnits.value.count { it.kosId == currentRoom.kosId && it.isOccupied }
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

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.updateRoomOccupant(roomUnitUuid, isOccupied, cleanName)
                updatedKos?.let {
                    repo.upsertKos(it.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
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
            val newId = (_kosList.value.maxOfOrNull { it.id } ?: 0) + 1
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
                    repo.upsertKos(newKos.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                    repo.replaceRoomUnitsForKos(newKos.id, safeTotal, safeAvail)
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
                    repo.upsertKos(target.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                    repo.replaceRoomUnitsForKos(target.id, safeTotal, safeAvail)
                    triggerBackgroundSync()
                }
            }
        }
    }

    fun deleteKos(kosId: Int) {
        _kosList.update { list -> list.filterNot { it.id == kosId } }
        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.softDeleteKos(kosId)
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
        var seq = _invoices.value.size + 1
        val ym = DateTimeUtils.formatInvoiceYearMonth()
        val roomCode = roomNumber.trim().uppercase().replace("-", "").ifBlank { "A01" }
        var invoiceId = "INV-$ym-$roomCode-$seq"
        while (_invoices.value.any { it.invoiceId == invoiceId }) {
            seq++
            invoiceId = "INV-$ym-$roomCode-$seq"
        }
        val total = rentAmount + electricityFee + waterFee + laundryFee
        val cleanTenantName = tenantName.trim().ifBlank { "Penghuni Kos" }
        val matchedApp = _applications.value.firstOrNull {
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
            vaNumber = "8808 0123 4567 90${seq.toString().padStart(2, '0')}",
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
        return newInvoice
    }

    fun markInvoicePaid(invoiceId: String, paymentMethod: String, paymentProofUri: String = "") {
        val targetInvoice = _invoices.value.find { it.invoiceId == invoiceId } ?: return
        if (targetInvoice.status == "Lunas") return

        val nowTimestamp = DateTimeUtils.formatCurrentTimestamp()
        val resolvedProof = paymentProofUri.ifBlank { targetInvoice.paymentProofUri }
        val paidInvoice = targetInvoice.copy(
            status = "Lunas",
            paymentProofUri = resolvedProof
        )
        _invoices.update { list ->
            list.map { inv -> if (inv.invoiceId == invoiceId) paidInvoice else inv }
        }

        val paidNotification = NotificationItem(
            id = "$invoiceId-PAID",
            title = "Pembayaran ${targetInvoice.period} berhasil",
            description = "$invoiceId (${targetInvoice.kosName}) - ${formatRupiah(targetInvoice.totalAmount)} diterima melalui $paymentMethod",
            timestamp = nowTimestamp,
            type = "PAYMENT",
            statusBadge = "Lunas",
            isPaid = true,
            recipientEmail = targetInvoice.tenantEmail
        )

        _notifications.update { list ->
            val updated = list.map { notif ->
                if (notif.id == invoiceId && !notif.isPaid) {
                    notif.copy(statusBadge = "Lunas", isPaid = true)
                } else {
                    notif
                }
            }
            listOf(paidNotification) + updated
        }

        localRepository?.let { repo ->
            ioScope.launch(dbWriteDispatcher) {
                repo.upsertInvoice(paidInvoice.toEntity(syncStatus = SyncStatus.PENDING_UPDATE))
                repo.upsertNotification(paidNotification.toEntity(syncStatus = SyncStatus.PENDING_CREATE))
                triggerBackgroundSync()
            }
        }
    }

    fun triggerBackgroundSync() {
        ioScope.launch {
            syncNow()
        }
    }

    private fun refreshPublicCatalogFromRemote() {
        val repo = localRepository ?: return
        val remote = remoteDataSource ?: return
        if (!remote.isAvailable) return
        ioScope.launch {
            remote.fetchAllKos().onSuccess { remoteKos ->
                repo.mergeRemoteKos(remoteKos.map { it.toLocalEntity() })
            }
            remote.fetchRoomUnits().onSuccess { remoteUnits ->
                repo.mergeRemoteRoomUnits(remoteUnits.map { it.toLocalEntity() })
            }
        }
    }

    suspend fun syncNow(): Result<Unit> = syncMutex.withLock {
        val repo = localRepository ?: return@withLock Result.success(Unit)
        val remote = remoteDataSource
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

                // 1. Push pending Kos changes (Owner only; clear stale tenant-side kos pending flags)
                repo.getPendingSyncKos().forEach { kosEntity ->
                    if (!isOwnerRole) {
                        repo.markKosSynced(kosEntity.id)
                    } else {
                        val resolvedImageUrl = if (kosEntity.imageUri.startsWith("/")) {
                            ImageRepository.uploadLocalFileToSupabase(
                                localPath = kosEntity.imageUri,
                                folder = "kos",
                                fileKey = "kos_${kosEntity.id}"
                            )?.also { uploadedUrl ->
                                repo.upsertKos(kosEntity.copy(imageUri = uploadedUrl))
                            } ?: kosEntity.imageUri
                        } else {
                            kosEntity.imageUri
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

                // 2. Push pending RoomUnits
                val pendingUnits = repo.getPendingSyncRoomUnits()
                if (pendingUnits.isNotEmpty()) {
                    remote.upsertRoomUnits(pendingUnits.map { it.toRemoteDto() })
                        .onSuccess {
                            pendingUnits.forEach { repo.markRoomUnitSynced(it.uuid) }
                        }
                        .onFailure { if (firstError == null) firstError = it }
                }

                // 3. Push pending RentalApplications (upload local KTP if present)
                val tenantUserIdForWrite = if (_userSession.value.role == UserRole.TENANT) userId else null
                repo.getPendingSyncApplications().forEach { appEntity ->
                    val resolvedKtp = if (appEntity.ktpImageUri.startsWith("/")) {
                        ImageRepository.uploadLocalFileToSupabase(
                            localPath = appEntity.ktpImageUri,
                            folder = "ktp",
                            fileKey = appEntity.id
                        )?.also { uploadedUrl ->
                            repo.upsertApplication(appEntity.copy(ktpImageUri = uploadedUrl))
                        } ?: appEntity.ktpImageUri
                    } else {
                        appEntity.ktpImageUri
                    }
                    remote.upsertApplication(
                        appEntity.copy(ktpImageUri = resolvedKtp).toRemoteDto(tenantUserId = tenantUserIdForWrite)
                    )
                        .onSuccess { repo.markApplicationSynced(appEntity.id) }
                        .onFailure { if (firstError == null) firstError = it }
                }

                // 4. Push pending Invoices (upload local payment proof if present)
                repo.getPendingSyncInvoices().forEach { invEntity ->
                    val resolvedProof = if (invEntity.paymentProofUri.startsWith("/")) {
                        ImageRepository.uploadLocalFileToSupabase(
                            localPath = invEntity.paymentProofUri,
                            folder = "payments",
                            fileKey = invEntity.invoiceId
                        )?.also { uploadedUrl ->
                            repo.upsertInvoice(invEntity.copy(paymentProofUri = uploadedUrl))
                        } ?: invEntity.paymentProofUri
                    } else {
                        invEntity.paymentProofUri
                    }
                    remote.upsertInvoice(
                        invEntity.copy(paymentProofUri = resolvedProof).toRemoteDto(tenantUserId = tenantUserIdForWrite)
                    )
                        .onSuccess { repo.markInvoiceSynced(invEntity.invoiceId) }
                        .onFailure { if (firstError == null) firstError = it }
                }

                // 5. Push pending Notifications
                repo.getPendingSyncNotifications().forEach { notifEntity ->
                    remote.upsertNotification(notifEntity.toRemoteDto())
                        .onSuccess { repo.markNotificationSynced(notifEntity.id) }
                        .onFailure { if (firstError == null) firstError = it }
                }
            } else if (_userSession.value.isLoggedIn) {
                firstError = IllegalStateException("Sesi login server belum aktif. Silakan keluar lalu masuk ulang dengan email & kata sandi.")
            }

            // 6. Pull remote updates (last-write-wins merge into Room SSOT)
            remote.fetchAllKos()
                .onSuccess { list -> repo.mergeRemoteKos(list.map { it.toLocalEntity() }) }
                .onFailure { if (firstError == null) firstError = it }

            remote.fetchRoomUnits()
                .onSuccess { list -> repo.mergeRemoteRoomUnits(list.map { it.toLocalEntity() }) }
                .onFailure { if (firstError == null) firstError = it }

            if (userId != null) {
                remote.fetchApplications()
                    .onSuccess { list -> repo.mergeRemoteApplications(list.map { it.toLocalEntity() }) }
                    .onFailure { if (firstError == null) firstError = it }

                remote.fetchInvoices()
                    .onSuccess { list -> repo.mergeRemoteInvoices(list.map { it.toLocalEntity() }) }
                    .onFailure { if (firstError == null) firstError = it }

                remote.fetchNotifications()
                    .onSuccess { list -> repo.mergeRemoteNotifications(list.map { it.toLocalEntity() }) }
                    .onFailure { if (firstError == null) firstError = it }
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
}
