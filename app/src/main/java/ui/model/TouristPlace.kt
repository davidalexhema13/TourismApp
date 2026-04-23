package com.turismomedellin.tourismapp.model



data class TouristPlace(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val imagenes: List<String> = emptyList(), // 🔥 IMPORTANTE
    val latitude: Double? = null,
    val longitude: Double? = null,
    val openHour: String? = null,
    val closeHour: String? = null,
    val manualStatus: String? = null,
    val rating: Float = 0f
)