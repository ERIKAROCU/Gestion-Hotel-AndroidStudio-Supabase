package com.example.hotelmanager.ui.utils

import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.ClientRequestException
import org.json.JSONObject

// Función mágica para extraer el mensaje real
fun obtenerMensajeError(e: Exception): String {
    return try {
        when (e) {
            is RestException -> {
                // Supabase suele enviar el error en 'description' o 'error'
                e.description ?: e.message ?: "Error desconocido del servidor"
            }
            is ClientRequestException -> {
                // Si es un error HTTP puro, intentamos leer el JSON body
                // Nota: Esto requiere leer el stream, a veces es complejo en Ktor sincrónico.
                // Por simplicidad, devolvemos el status.
                "Error de conexión: ${e.response.status.value}"
            }
            else -> e.message ?: "Error inesperado"
        }
    } catch (parseError: Exception) {
        "Error al leer la respuesta: ${e.message}"
    }
}