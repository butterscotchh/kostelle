package org.umn.utsmap.data.model

data class Invoice(
    val invoiceId: String,
    val kosName: String,
    val roomNumber: String,
    val period: String,
    val dueDate: String,
    val rentAmount: Int,
    val electricityFee: Int,
    val waterFee: Int,
    val laundryFee: Int,
    val totalAmount: Int,
    val status: String,
    val vaNumber: String,
    val kosId: Int = 1,
    val tenantName: String = "Nadia Putri",
    val tenantEmail: String = "",
    val applicationId: String = "",
    val monthIndex: Int = 1,
    val durationMonths: Int = 1,
    val dueDateEpochDay: Long = 0L,
    val paymentProofUri: String = ""
)

fun parseDurationMonths(rentalDuration: String): Int {
    val match = Regex("""(\d+)\s*(bulan|bln)\b""", RegexOption.IGNORE_CASE).find(rentalDuration)
    val months = match?.groupValues?.getOrNull(1)?.toIntOrNull()
    return (months ?: 1).coerceAtLeast(1)
}