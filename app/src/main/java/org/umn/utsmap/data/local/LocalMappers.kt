package org.umn.utsmap.data.local

import org.umn.utsmap.data.local.entity.InvoiceEntity
import org.umn.utsmap.data.local.entity.KosEntity
import org.umn.utsmap.data.local.entity.NotificationEntity
import org.umn.utsmap.data.local.entity.RentalApplicationEntity
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.model.NotificationItem
import org.umn.utsmap.data.model.RentalApplication
import java.util.UUID

fun KosEntity.toDomain(): Kos = Kos(
    id = id,
    name = name,
    category = category,
    address = address,
    price = price,
    rating = rating,
    reviewCount = reviewCount,
    distanceToCampus = distanceToCampus,
    facilities = facilities,
    imageRes = imageRes,
    imageUri = imageUri,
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
    isFavorite = isFavorite
)

fun Kos.toEntity(
    uuid: String = UUID.randomUUID().toString(),
    syncStatus: String = SyncStatus.SYNCED,
    updatedAt: Long = System.currentTimeMillis(),
    isDeleted: Boolean = false
): KosEntity = KosEntity(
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
    imageUri = imageUri,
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
    syncStatus = syncStatus,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun RentalApplicationEntity.toDomain(): RentalApplication = RentalApplication(
    id = id,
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
    ktpImageUri = ktpImageUri
)

fun RentalApplication.toEntity(
    uuid: String = UUID.randomUUID().toString(),
    syncStatus: String = SyncStatus.SYNCED,
    updatedAt: Long = System.currentTimeMillis(),
    isDeleted: Boolean = false
): RentalApplicationEntity = RentalApplicationEntity(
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
    ktpImageUri = ktpImageUri,
    syncStatus = syncStatus,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun InvoiceEntity.toDomain(): Invoice = Invoice(
    invoiceId = invoiceId,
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
    paymentProofUri = paymentProofUri
)

fun Invoice.toEntity(
    uuid: String = UUID.randomUUID().toString(),
    syncStatus: String = SyncStatus.SYNCED,
    updatedAt: Long = System.currentTimeMillis(),
    isDeleted: Boolean = false
): InvoiceEntity = InvoiceEntity(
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
    paymentProofUri = paymentProofUri,
    syncStatus = syncStatus,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)

fun NotificationEntity.toDomain(): NotificationItem = NotificationItem(
    id = id,
    title = title,
    description = description,
    timestamp = timestamp,
    type = type,
    statusBadge = statusBadge,
    isPaid = isPaid,
    recipientEmail = recipientEmail
)

fun NotificationItem.toEntity(
    uuid: String = UUID.randomUUID().toString(),
    syncStatus: String = SyncStatus.SYNCED,
    updatedAt: Long = System.currentTimeMillis(),
    isDeleted: Boolean = false
): NotificationEntity = NotificationEntity(
    id = id,
    uuid = uuid,
    title = title,
    description = description,
    timestamp = timestamp,
    type = type,
    statusBadge = statusBadge,
    isPaid = isPaid,
    recipientEmail = recipientEmail,
    syncStatus = syncStatus,
    updatedAt = updatedAt,
    isDeleted = isDeleted
)
