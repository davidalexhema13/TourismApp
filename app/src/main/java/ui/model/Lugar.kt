package com.turismomedellin.tourismapp.model

data class Lugar(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val direccion: String?,
    val latitud: Double,
    val longitud: Double,
    val imagen_url: String?,
    val categoria_id: Int
)