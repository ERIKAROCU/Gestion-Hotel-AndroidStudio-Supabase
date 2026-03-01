package com.example.hotelmanager.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hotelmanager.R
import com.example.hotelmanager.data.EmpleadoService
import com.example.hotelmanager.data.SupabaseClient
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class PerfilActivity : AppCompatActivity() {

    // Variables de la interfaz
    private lateinit var etDoc: EditText
    private lateinit var etNom: EditText
    private lateinit var etApe: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPass: EditText
    private lateinit var etConfirmaPass: EditText
    private lateinit var btnGuardar: Button

    // Variables de datos del usuario
    private var miEmailOriginal: String = ""
    private var miRol: String = ""

    // CICLO DE VIDA DE LA ACTIVIDAD
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_empleado)

        inicializarVistas()
        cargarDatosActuales()
    }

    // CONFIGURACIÓN DE INTERFAZ
    // Vincula los elementos visuales con el código
    private fun inicializarVistas() {
        val tvTitulo = findViewById<TextView>(R.id.tvDialogTitulo)
        etDoc = findViewById(R.id.etDialogDocumento)
        etNom = findViewById(R.id.etDialogNombres)
        etApe = findViewById(R.id.etDialogApellidos)
        etEmail = findViewById(R.id.etDialogEmail)
        etPass = findViewById(R.id.etDialogPass)
        etConfirmaPass = findViewById(R.id.etDialogConfirmaPass)
        btnGuardar = findViewById<Button>(R.id.btnDialogGuardar)

        val spRol = findViewById<Spinner>(R.id.spDialogRol)

        // Ajustes iniciales de la vista
        tvTitulo.text = "Mi Perfil"
        spRol.visibility = View.GONE

        // Evento de clic para guardar
        btnGuardar.setOnClickListener {
            validarYConfirmar()
        }
    }

    // AUTENTICACIÓN Y CARGA DE DATOS
    // Obtiene la sesión actual y llena los campos
    private fun cargarDatosActuales() {
        lifecycleScope.launch {
            try {
                // Borra caché local y trae datos frescos de la nube
                SupabaseClient.client.auth.refreshCurrentSession()
            } catch (e: Exception) {
                // Ignoramos error si no hay conexión en ese instante
            }

            val usuario = SupabaseClient.client.auth.currentUserOrNull() ?: return@launch

            // Asignación de roles y datos originales
            miRol = usuario.userMetadata?.get("rol")?.jsonPrimitive?.contentOrNull ?: "empleado"
            miEmailOriginal = usuario.email ?: ""

            // Llenado de campos en la pantalla
            etDoc.setText(usuario.userMetadata?.get("documento_nro")?.jsonPrimitive?.contentOrNull ?: "")
            etNom.setText(usuario.userMetadata?.get("nombres")?.jsonPrimitive?.contentOrNull ?: "")
            etApe.setText(usuario.userMetadata?.get("apellidos")?.jsonPrimitive?.contentOrNull ?: "")
            etEmail.setText(miEmailOriginal)

            // Reglas de seguridad visuales basadas en el rol
            etEmail.isEnabled = (miRol == "admin")
            etPass.hint = "Nueva contraseña (opcional)"
        }
    }

    // VALIDACIÓN DE FORMULARIO
    // Revisa que no haya campos vacíos o mal escritos
    private fun validarYConfirmar() {
        // Limpieza de errores visuales previos
        etDoc.error = null; etNom.error = null; etApe.error = null;
        etPass.error = null; etConfirmaPass.error = null; etEmail.error = null

        val nuevoDoc = etDoc.text.toString().trim()
        val nuevoNom = etNom.text.toString().trim()
        val nuevoApe = etApe.text.toString().trim()
        val nuevoEmail = etEmail.text.toString().trim()
        val pass = etPass.text.toString()
        val passConfirm = etConfirmaPass.text.toString()

        var esValido = true

        // Validaciones de campos obligatorios
        if (nuevoDoc.isEmpty()) { etDoc.error = "Campo requerido"; esValido = false }
        if (nuevoNom.isEmpty()) { etNom.error = "Campo requerido"; esValido = false }
        if (nuevoApe.isEmpty()) { etApe.error = "Campo requerido"; esValido = false }

        // Validación de correo solo si el usuario tiene permiso (Admin)
        if (miRol == "admin" && (nuevoEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(nuevoEmail).matches())) {
            etEmail.error = "Correo electrónico inválido"
            esValido = false
        }

        // Validación de formato de contraseña
        if (pass.isNotEmpty()) {
            if (pass.length < 6) {
                etPass.error = "Mínimo 6 caracteres"
                esValido = false
            }
            if (pass != passConfirm) {
                etConfirmaPass.error = "Las contraseñas no coinciden"
                esValido = false
            }
        }

        if (!esValido) return

        mostrarDialogoConfirmacion(nuevoDoc, nuevoNom, nuevoApe, nuevoEmail, pass)
    }

    // INTERACCIÓN DEL USUARIO
    // Muestra alerta antes de procesar la solicitud
    private fun mostrarDialogoConfirmacion(
        nuevoDoc: String, nuevoNom: String, nuevoApe: String, nuevoEmail: String, pass: String
    ) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar Cambios")
            .setMessage("¿Estás seguro de que deseas actualizar tu perfil?")
            .setPositiveButton("Sí, guardar") { _, _ ->

                // Empaquetado de datos a enviar
                val datos = buildJsonObject {
                    put("id", SupabaseClient.client.auth.currentUserOrNull()?.id ?: "")
                    put("documento_nro", nuevoDoc)
                    put("nombres", nuevoNom)
                    put("apellidos", nuevoApe)
                    put("email", nuevoEmail)
                    if (pass.isNotEmpty()) put("password", pass)
                }

                actualizarPerfilEnNube(datos)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // CONEXIÓN CON EL SERVIDOR (BACKEND)
    // Envía la petición a Supabase y procesa la respuesta
    private fun actualizarPerfilEnNube(datos: kotlinx.serialization.json.JsonObject) {
        lifecycleScope.launch {
            try {
                // Bloqueo de botón mientras carga
                btnGuardar.isEnabled = false
                btnGuardar.text = "Guardando..."

                EmpleadoService.ejecutarAccion("editar", datos)

                Toast.makeText(this@PerfilActivity, "Perfil actualizado con éxito", Toast.LENGTH_LONG).show()
                finish()

            } catch (e: Exception) {
                // Traducción de errores del servidor a la interfaz
                val mensajeBruto = (e.message ?: "").uppercase()

                if (mensajeBruto.contains("ERROR_DOCUMENTO")) {
                    etDoc.error = "Este DNI/RUC ya está registrado"
                    etDoc.requestFocus()
                }
                else if (mensajeBruto.contains("ERROR_CORREO")) {
                    etEmail.error = "Este correo ya está en uso"
                    etEmail.requestFocus()
                }
                else {
                    Toast.makeText(this@PerfilActivity, "Error de validación. Intente nuevamente.", Toast.LENGTH_LONG).show()
                }
            } finally {
                // Restauración de estado del botón
                btnGuardar.isEnabled = true
                btnGuardar.text = "Guardar Cambios"
            }
        }
    }
}