package com.example.hotelmanager.data

import com.example.hotelmanager.model.Empleado
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

object EmpleadoService {

    private const val FUNCION_BACKEND = "hm-gestion-empleados"

    // 1. FUNCIÓN PARA LISTAR (Devuelve una lista limpia)
    suspend fun listarEmpleados(): List<Empleado> {
        val params = buildJsonObject {
            put("action", "listar")
        }

        val respuesta = SupabaseClient.client.functions.invoke(FUNCION_BACKEND, params)

        // Supabase nos devuelve el JSON string, lo convertimos a Lista de Objetos
        // Usamos ignoreUnknownKeys = true por si el backend manda campos extra que no usamos
        return Json { ignoreUnknownKeys = true }.decodeFromString(respuesta.body() ?: "[]")
    }

    // 2. FUNCIÓN GENÉRICA PARA CREAR, EDITAR, ELIMINAR, ESTADO
    // Como todas devuelven un mensajito simple, usamos una sola función
    suspend fun ejecutarAccion(accion: String, datosExtra: JsonObject) {
        // Construimos el JSON final mezclando la acción + los datos
        val params = buildJsonObject {
            put("action", accion)
            // Desempaquetamos los datos que nos mandan y los metemos aquí
            datosExtra.forEach { (key, element) -> put(key, element) }
        }

        // Llamamos a la función
        SupabaseClient.client.functions.invoke(FUNCION_BACKEND, params)
        // Si no lanza error, es que todo salió bien (El backend lanza error 400 si falla)
    }

    suspend fun obtenerEstado(idUsuario: String): Boolean {
        val params = buildJsonObject {
            put("action", "ver_estado")
            put("id", idUsuario)
        }

        val respuesta = SupabaseClient.client.functions.invoke(FUNCION_BACKEND, params)

        // Convertimos la respuesta { "activo": true } a un Boolean
        val json = Json { ignoreUnknownKeys = true }.parseToJsonElement(respuesta.body() ?: "{}")

        // Si no encontramos el dato, por seguridad asumimos false (bloqueado) hasta comprobar lo contrario
        // O true si prefieres ser permisivo.
        return json.jsonObject["activo"]?.jsonPrimitive?.booleanOrNull ?: true
    }
}