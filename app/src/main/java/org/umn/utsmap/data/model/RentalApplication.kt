package org.umn.utsmap.data.model

data class RentalApplication(
    val id: String,
    val kosId: Int,
    val kosName: String,
    val roomNumber: String,
    val monthlyPrice: Int,
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val rentalDuration: String,
    val startDate: String,
    val startDateIso: String = "",
    val notes: String,
    val status: String,
    val invoiceId: String,
    val submittedAt: String,
    val ktpImageUri: String = ""
)
