package org.umn.utsmap.data.model

data class Kos(
    val id: Int,
    val name: String,
    val category: String,
    val address: String,
    val price: String,
    val rating: Double,
    val reviewCount: Int,
    val distanceToCampus: String,
    val facilities: List<String>,
    val imageRes: String,
    val imageUri: String = "",
    val priceInt: Int = 1200000,
    val electricityFee: Int = 100000,
    val waterFee: Int = 50000,
    val laundryFee: Int = 75000,
    val availableRooms: Int = 3,
    val totalRooms: Int = 8,
    val roomType: String = "Putri",
    val distanceMeters: Int = 800,
    val latitude: Double = -7.7689,
    val longitude: Double = 110.3765,
    val isFavorite: Boolean = false
) {
    val totalWithLaundry: Int
        get() = priceInt + electricityFee + waterFee + laundryFee

    val occupiedRooms: Int
        get() = (totalRooms - availableRooms).coerceAtLeast(0)
}