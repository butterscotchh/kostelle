package org.umn.utsmap.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.entity.InvoiceEntity
import org.umn.utsmap.data.local.entity.KosEntity
import org.umn.utsmap.data.local.entity.LocalAccountEntity
import org.umn.utsmap.data.local.entity.NotificationEntity
import org.umn.utsmap.data.local.entity.RentalApplicationEntity
import org.umn.utsmap.data.local.entity.RoomUnitEntity

@Serializable
data class ProfileDto(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("role") val role: String,
    @SerialName("phone_number") val phoneNumber: String = "",
    @SerialName("address") val address: String = "",
    @SerialName("occupation_or_business") val occupationOrBusiness: String = "",
    @SerialName("emergency_or_bank_info") val emergencyOrBankInfo: String = "",
    @SerialName("bio") val bio: String = "",
    @SerialName("profile_image_url") val profileImageUrl: String = "",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class KosDto(
    @SerialName("id") val id: Int,
    @SerialName("uuid") val uuid: String,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("category") val category: String,
    @SerialName("address") val address: String,
    @SerialName("price") val price: String,
    @SerialName("rating") val rating: Double = 5.0,
    @SerialName("review_count") val reviewCount: Int = 1,
    @SerialName("distance_to_campus") val distanceToCampus: String = "",
    @SerialName("facilities") val facilities: List<String> = emptyList(),
    @SerialName("image_res") val imageRes: String = "kos1",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("price_int") val priceInt: Int,
    @SerialName("electricity_fee") val electricityFee: Int = 0,
    @SerialName("water_fee") val waterFee: Int = 0,
    @SerialName("laundry_fee") val laundryFee: Int = 0,
    @SerialName("available_rooms") val availableRooms: Int = 0,
    @SerialName("total_rooms") val totalRooms: Int = 1,
    @SerialName("room_type") val roomType: String = "Campur",
    @SerialName("distance_meters") val distanceMeters: Int = 1000,
    @SerialName("latitude") val latitude: Double = -7.7689,
    @SerialName("longitude") val longitude: Double = 110.3765,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class RoomUnitDto(
    @SerialName("uuid") val uuid: String,
    @SerialName("kos_id") val kosId: Int,
    @SerialName("room_number") val roomNumber: String,
    @SerialName("is_occupied") val isOccupied: Boolean = false,
    @SerialName("tenant_name") val tenantName: String = "",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class RentalApplicationDto(
    @SerialName("id") val id: String,
    @SerialName("uuid") val uuid: String,
    @SerialName("tenant_user_id") val tenantUserId: String? = null,
    @SerialName("kos_id") val kosId: Int,
    @SerialName("kos_name") val kosName: String,
    @SerialName("room_number") val roomNumber: String,
    @SerialName("monthly_price") val monthlyPrice: Int,
    @SerialName("full_name") val fullName: String,
    @SerialName("phone_number") val phoneNumber: String,
    @SerialName("email") val email: String,
    @SerialName("rental_duration") val rentalDuration: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("start_date_iso") val startDateIso: String = "",
    @SerialName("notes") val notes: String = "",
    @SerialName("status") val status: String,
    @SerialName("invoice_id") val invoiceId: String = "",
    @SerialName("submitted_at") val submittedAt: String,
    @SerialName("ktp_image_url") val ktpImageUrl: String = "",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class InvoiceDto(
    @SerialName("invoice_id") val invoiceId: String,
    @SerialName("uuid") val uuid: String,
    @SerialName("tenant_user_id") val tenantUserId: String? = null,
    @SerialName("kos_name") val kosName: String,
    @SerialName("room_number") val roomNumber: String,
    @SerialName("period") val period: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("rent_amount") val rentAmount: Int,
    @SerialName("electricity_fee") val electricityFee: Int,
    @SerialName("water_fee") val waterFee: Int,
    @SerialName("laundry_fee") val laundryFee: Int,
    @SerialName("total_amount") val totalAmount: Int,
    @SerialName("status") val status: String,
    @SerialName("va_number") val vaNumber: String,
    @SerialName("kos_id") val kosId: Int,
    @SerialName("tenant_name") val tenantName: String,
    @SerialName("tenant_email") val tenantEmail: String = "",
    @SerialName("application_id") val applicationId: String = "",
    @SerialName("month_index") val monthIndex: Int = 1,
    @SerialName("duration_months") val durationMonths: Int = 1,
    @SerialName("due_date_epoch_day") val dueDateEpochDay: Long = 0L,
    @SerialName("payment_proof_url") val paymentProofUrl: String = "",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

@Serializable
data class NotificationDto(
    @SerialName("id") val id: String,
    @SerialName("uuid") val uuid: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String,
    @SerialName("timestamp") val timestamp: String,
    @SerialName("type") val type: String,
    @SerialName("status_badge") val statusBadge: String? = null,
    @SerialName("is_paid") val isPaid: Boolean = false,
    @SerialName("recipient_email") val recipientEmail: String = "",
    @SerialName("updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @SerialName("is_deleted") val isDeleted: Boolean = false
)

fun KosEntity.toRemoteDto(ownerId: String? = null): KosDto = KosDto(
    id = id,
    uuid = uuid,
    ownerId = ownerId,
    name = name,
    category = category,
    address = address,
    price = price,
    rating = rating,
    reviewCount = reviewCount,
    distanceToCampus = distanceToCampus,
    facilities = facilities,
    imageRes = imageRes,
    imageUrl = imageUri,
    priceInt = priceInt,
    electricityFee = electricityFee,
    waterFee = waterFee,
    laundryFee = laundryFee,
    availableRooms = availableRooms,
    totalRooms = totalRooms,
    roomType = roomType,
    distanceMeters = distanceMeters,
    latitude = latitude,
    longitude = longitude,
    isFavorite = isFavorite,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun KosDto.toLocalEntity(localFavoriteOverride: Boolean? = null): KosEntity = KosEntity(
    id = id,
    uuid = uuid,
    name = name,
    category = category,
    address = address,
    price = price,
    rating = rating,
    reviewCount = reviewCount,
    distanceToCampus = distanceToCampus,
    facilities = facilities,
    imageRes = imageRes,
    imageUri = imageUrl,
    priceInt = priceInt,
    electricityFee = electricityFee,
    waterFee = waterFee,
    laundryFee = laundryFee,
    availableRooms = availableRooms,
    totalRooms = totalRooms,
    roomType = roomType,
    distanceMeters = distanceMeters,
    latitude = latitude,
    longitude = longitude,
    isFavorite = localFavoriteOverride ?: isFavorite,
    syncStatus = SyncStatus.SYNCED,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun RoomUnitEntity.toRemoteDto(): RoomUnitDto = RoomUnitDto(
    uuid = uuid,
    kosId = kosId,
    roomNumber = roomNumber,
    isOccupied = isOccupied,
    tenantName = tenantName,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun RoomUnitDto.toLocalEntity(): RoomUnitEntity = RoomUnitEntity(
    uuid = uuid,
    kosId = kosId,
    roomNumber = roomNumber,
    isOccupied = isOccupied,
    tenantName = tenantName,
    syncStatus = SyncStatus.SYNCED,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun RentalApplicationEntity.toRemoteDto(tenantUserId: String? = null): RentalApplicationDto = RentalApplicationDto(
    id = id,
    uuid = uuid,
    tenantUserId = tenantUserId,
    kosId = kosId,
    kosName = kosName,
    roomNumber = roomNumber,
    monthlyPrice = monthlyPrice,
    fullName = fullName,
    phoneNumber = phoneNumber,
    email = email,
    rentalDuration = rentalDuration,
    startDate = startDate,
    startDateIso = startDateIso,
    notes = notes,
    status = status,
    invoiceId = invoiceId,
    submittedAt = submittedAt,
    ktpImageUrl = ktpImageUri,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun RentalApplicationDto.toLocalEntity(): RentalApplicationEntity = RentalApplicationEntity(
    id = id,
    uuid = uuid,
    kosId = kosId,
    kosName = kosName,
    roomNumber = roomNumber,
    monthlyPrice = monthlyPrice,
    fullName = fullName,
    phoneNumber = phoneNumber,
    email = email,
    rentalDuration = rentalDuration,
    startDate = startDate,
    startDateIso = startDateIso,
    notes = notes,
    status = status,
    invoiceId = invoiceId,
    submittedAt = submittedAt,
    ktpImageUri = ktpImageUrl,
    syncStatus = SyncStatus.SYNCED,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun InvoiceEntity.toRemoteDto(tenantUserId: String? = null): InvoiceDto = InvoiceDto(
    invoiceId = invoiceId,
    uuid = uuid,
    tenantUserId = tenantUserId,
    kosName = kosName,
    roomNumber = roomNumber,
    period = period,
    dueDate = dueDate,
    rentAmount = rentAmount,
    electricityFee = electricityFee,
    waterFee = waterFee,
    laundryFee = laundryFee,
    totalAmount = totalAmount,
    status = status,
    vaNumber = vaNumber,
    kosId = kosId,
    tenantName = tenantName,
    tenantEmail = tenantEmail,
    applicationId = applicationId,
    monthIndex = monthIndex,
    durationMonths = durationMonths,
    dueDateEpochDay = dueDateEpochDay,
    paymentProofUrl = paymentProofUri,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun InvoiceDto.toLocalEntity(): InvoiceEntity = InvoiceEntity(
    invoiceId = invoiceId,
    uuid = uuid,
    kosName = kosName,
    roomNumber = roomNumber,
    period = period,
    dueDate = dueDate,
    rentAmount = rentAmount,
    electricityFee = electricityFee,
    waterFee = waterFee,
    laundryFee = laundryFee,
    totalAmount = totalAmount,
    status = status,
    vaNumber = vaNumber,
    kosId = kosId,
    tenantName = tenantName,
    tenantEmail = tenantEmail,
    applicationId = applicationId,
    monthIndex = monthIndex,
    durationMonths = durationMonths,
    dueDateEpochDay = dueDateEpochDay,
    paymentProofUri = paymentProofUrl,
    syncStatus = SyncStatus.SYNCED,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun NotificationEntity.toRemoteDto(): NotificationDto = NotificationDto(
    id = id,
    uuid = uuid,
    title = title,
    description = description,
    timestamp = timestamp,
    type = type,
    statusBadge = statusBadge,
    isPaid = isPaid,
    recipientEmail = recipientEmail,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun NotificationDto.toLocalEntity(): NotificationEntity = NotificationEntity(
    id = id,
    uuid = uuid,
    title = title,
    description = description,
    timestamp = timestamp,
    type = type,
    statusBadge = statusBadge,
    isPaid = isPaid,
    recipientEmail = recipientEmail,
    syncStatus = SyncStatus.SYNCED,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun ProfileDto.toLocalAccountEntity(isActiveSession: Boolean = true): LocalAccountEntity = LocalAccountEntity(
    email = email.trim().lowercase(),
    fullName = fullName,
    role = role,
    phoneNumber = phoneNumber,
    address = address,
    occupationOrBusiness = occupationOrBusiness,
    emergencyOrBankInfo = emergencyOrBankInfo,
    bio = bio,
    profileImageUri = profileImageUrl,
    isActiveSession = isActiveSession,
    updatedAt = updatedAt
)
