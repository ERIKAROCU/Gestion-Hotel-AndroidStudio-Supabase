package com.example.hotelmanager.model

import kotlinx.serialization.Serializable

@Serializable
data class Empleado(
    val id: String,
    val email: String,
    val nombres: String,
    val apellidos: String,
    val rol: String,
    val activo: Boolean = true,
    val documento_nro: String? = null
)