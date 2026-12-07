package org.umn.utsmap.data.model

import org.umn.utsmap.util.DateTimeUtils

data class ApplicationForm(
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val rentalDuration: String,
    val startDate: String,
    val startDateIso: String = DateTimeUtils.today().toString(),
    val notes: String,
    val ktpImageUri: String = ""
)