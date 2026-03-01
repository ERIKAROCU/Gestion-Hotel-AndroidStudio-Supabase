package com.example.hotelmanager.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.hotelmanager.R
import com.example.hotelmanager.data.EmpleadoService
import com.example.hotelmanager.data.SupabaseClient
import com.example.hotelmanager.model.Empleado
import com.example.hotelmanager.ui.utils.obtenerMensajeError
import com.google.android.material.floatingactionbutton.FloatingActionButton
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ListaEmpleadosActivity : AppCompatActivity() {

    // Variables de la interfaz
    private lateinit var recycler: RecyclerView

    // CICLO DE VIDA DE LA ACTIVIDAD
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_empleados)

        verificarAcceso()
        inicializarVistas()
        cargarLista()
    }

    // CONFIGURACIÓN Y SEGURIDAD
    // Verifica si el usuario tiene permiso para estar en esta pantalla
    private fun verificarAcceso() {
        val rol = SupabaseClient.client.auth.currentUserOrNull()?.userMetadata?.get("rol").toString().replace("\"", "")
        if (rol != "admin" && rol != "gerente") {
            Toast.makeText(this, "Acceso denegado", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // Vincula los elementos visuales y sus eventos
    private fun inicializarVistas() {
        recycler = findViewById(R.id.rvEmpleados)
        recycler.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fabAgregar).setOnClickListener {
            mostrarDialogo(null)
        }
    }

    // MANEJO DE DATOS (LISTA)
    // Descarga la lista de empleados desde la nube
    private fun cargarLista() {
        lifecycleScope.launch {
            try {
                val miId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: ""
                val lista = EmpleadoService.listarEmpleados()

                recycler.adapter = EmpleadoAdapter(
                    lista, miId,
                    onEditarClick = { emp -> mostrarDialogo(emp) },
                    onEstadoClick = { emp -> toggleEstado(emp) },
                    onEliminarClick = { emp -> confirmarEliminar(emp) }
                )
            } catch (e: Exception) {
                Toast.makeText(this@ListaEmpleadosActivity, obtenerMensajeError(e), Toast.LENGTH_LONG).show()
            }
        }
    }

    // INTERFAZ DEL FORMULARIO (DIÁLOGO)
    // Construye y muestra la ventana emergente para crear/editar
    private fun mostrarDialogo(empleado: Empleado?) {
        val view = layoutInflater.inflate(R.layout.dialog_empleado, null)

        val tvTitulo = view.findViewById<TextView>(R.id.tvDialogTitulo)
        val etDoc = view.findViewById<EditText>(R.id.etDialogDocumento)
        val etNom = view.findViewById<EditText>(R.id.etDialogNombres)
        val etApe = view.findViewById<EditText>(R.id.etDialogApellidos)
        val etEmail = view.findViewById<EditText>(R.id.etDialogEmail)
        val etPass = view.findViewById<EditText>(R.id.etDialogPass)
        val etConfirmaPass = view.findViewById<EditText>(R.id.etDialogConfirmaPass)
        val spRol = view.findViewById<Spinner>(R.id.spDialogRol)

        // Oculta el botón propio del XML para usar los nativos del Dialog
        view.findViewById<Button>(R.id.btnDialogGuardar)?.visibility = View.GONE

        tvTitulo.text = if (empleado == null) "Nuevo Empleado" else "Editar Empleado"
        configurarSpinnerRoles(spRol)

        val soyYo = (empleado != null && empleado.id == SupabaseClient.client.auth.currentUserOrNull()?.id)

        // Llena los datos si estamos editando
        if (empleado != null) {
            etDoc.setText(empleado.documento_nro ?: "")
            etNom.setText(empleado.nombres)
            etApe.setText(empleado.apellidos)
            etEmail.setText(empleado.email)
            etPass.hint = "Dejar vacío para mantener"
            seleccionarRolEnSpinner(spRol, empleado.rol)
        } else {
            etPass.hint = "Obligatorio (Min. 6 caracteres)"
        }

        // Restricción visual: Un usuario no puede cambiar su propio rol desde aquí
        if (soyYo) {
            spRol.isEnabled = false
            spRol.alpha = 0.5f
        }

        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton("Guardar", null) // Nulo para evitar cierre automático
            .setNegativeButton("Cancelar", null)
            .create()

        // Evento que captura el clic en "Guardar"
        dialog.setOnShowListener {
            val btnGuardar = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnGuardar.setOnClickListener {
                procesarFormulario(view, dialog, empleado, btnGuardar)
            }
        }
        dialog.show()
    }

    // Configura las opciones del selector de roles
    private fun configurarSpinnerRoles(spRol: Spinner) {
        val roles = listOf("recepcionista", "admin", "limpieza", "gerente")
        spRol.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, roles)
    }

    // Selecciona el rol correspondiente si estamos editando
    private fun seleccionarRolEnSpinner(spRol: Spinner, rol: String) {
        val adapter = spRol.adapter as ArrayAdapter<String>
        val rolIndex = (0 until adapter.count).firstOrNull { adapter.getItem(it) == rol } ?: -1
        if (rolIndex >= 0) spRol.setSelection(rolIndex)
    }

    // LÓGICA DE VALIDACIÓN DEL FORMULARIO
    // Extrae datos, valida y decide si guarda o pide confirmación
    private fun procesarFormulario(view: View, dialog: AlertDialog, empleado: Empleado?, btnGuardar: Button) {
        val etDoc = view.findViewById<EditText>(R.id.etDialogDocumento)
        val etNom = view.findViewById<EditText>(R.id.etDialogNombres)
        val etApe = view.findViewById<EditText>(R.id.etDialogApellidos)
        val etEmail = view.findViewById<EditText>(R.id.etDialogEmail)
        val etPass = view.findViewById<EditText>(R.id.etDialogPass)
        val etConfirmaPass = view.findViewById<EditText>(R.id.etDialogConfirmaPass)
        val spRol = view.findViewById<Spinner>(R.id.spDialogRol)

        // Limpia errores visuales previos
        etDoc.error = null; etNom.error = null; etApe.error = null;
        etEmail.error = null; etPass.error = null; etConfirmaPass.error = null

        val nuevoDoc = etDoc.text.toString().trim()
        val nuevoNom = etNom.text.toString().trim()
        val nuevoApe = etApe.text.toString().trim()
        val nuevoEmail = etEmail.text.toString().trim()
        val pass = etPass.text.toString()
        val passConfirm = etConfirmaPass.text.toString()
        val rolSeleccionado = spRol.selectedItem.toString()

        var esValido = true

        // Validaciones locales
        if (nuevoDoc.isEmpty()) { etDoc.error = "Campo requerido"; esValido = false }
        if (nuevoNom.isEmpty()) { etNom.error = "Campo requerido"; esValido = false }
        if (nuevoApe.isEmpty()) { etApe.error = "Campo requerido"; esValido = false }
        if (nuevoEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(nuevoEmail).matches()) {
            etEmail.error = "Correo electrónico inválido"; esValido = false
        }

        // Validación de contraseñas
        if (empleado == null && pass.isEmpty()) {
            etPass.error = "La contraseña es obligatoria"; esValido = false
        } else if (pass.isNotEmpty()) {
            if (pass.length < 6) { etPass.error = "Mínimo 6 caracteres"; esValido = false }
            if (pass != passConfirm) { etConfirmaPass.error = "Las contraseñas no coinciden"; esValido = false }
        }

        if (!esValido) return

        // Empaquetado de datos
        val datosFormulario = buildJsonObject {
            if (empleado != null) put("id", empleado.id)
            put("documento_nro", nuevoDoc)
            put("nombres", nuevoNom)
            put("apellidos", nuevoApe)
            put("email", nuevoEmail)
            put("rol", rolSeleccionado)
            if (pass.isNotEmpty()) put("password", pass)
        }

        val accion = if (empleado == null) "crear" else "editar"

        // Confirmación especial para otorgar permisos de Admin
        if (rolSeleccionado == "admin" && empleado?.rol != "admin") {
            AlertDialog.Builder(this)
                .setTitle("Privilegios Críticos")
                .setMessage("Estás a punto de dar acceso total de Administrador a este usuario. ¿Estás seguro?")
                .setPositiveButton("Sí, ascender a Admin") { _, _ ->
                    guardarEmpleadoConEspera(accion, datosFormulario, dialog, etDoc, etEmail, btnGuardar)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        } else {
            guardarEmpleadoConEspera(accion, datosFormulario, dialog, etDoc, etEmail, btnGuardar)
        }
    }

    // CONEXIÓN CON EL SERVIDOR (BACKEND)
    // Envía los datos y maneja posibles errores de duplicidad
    private fun guardarEmpleadoConEspera(
        accion: String, datos: kotlinx.serialization.json.JsonObject, dialog: AlertDialog,
        etDoc: EditText, etEmail: EditText, btnGuardar: Button
    ) {
        lifecycleScope.launch {
            try {
                btnGuardar.isEnabled = false
                btnGuardar.text = "Guardando..."

                EmpleadoService.ejecutarAccion(accion, datos)

                cargarLista()
                Toast.makeText(this@ListaEmpleadosActivity, "¡Guardado con éxito!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()

            } catch (e: Exception) {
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
                    Toast.makeText(this@ListaEmpleadosActivity, "Error de validación. Intente nuevamente.", Toast.LENGTH_LONG).show()
                }
            } finally {
                btnGuardar.isEnabled = true
                btnGuardar.text = "Guardar"
            }
        }
    }

    // Acciones rápidas (No requieren ventana persistente)
    private fun toggleEstado(empleado: Empleado) {
        val nuevoEstado = !empleado.activo
        val accionTexto = if (nuevoEstado) "Activar" else "Desactivar"

        AlertDialog.Builder(this)
            .setTitle("$accionTexto Empleado")
            .setMessage("¿Confirmas cambiar el estado de ${empleado.nombres}?")
            .setPositiveButton("Sí") { _, _ ->
                val datos = buildJsonObject { put("id", empleado.id); put("activo", nuevoEstado) }
                procesarAccionSecundaria("cambiar_estado", datos)
            }
            .setNegativeButton("No", null).show()
    }

    private fun confirmarEliminar(empleado: Empleado) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Definitivamente")
            .setMessage("¿Borrar a ${empleado.nombres}? No se puede deshacer.")
            .setPositiveButton("ELIMINAR") { _, _ ->
                val datos = buildJsonObject { put("id", empleado.id) }
                procesarAccionSecundaria("eliminar", datos)
            }
            .setNegativeButton("Cancelar", null).show()
    }

    // Llama al servidor para acciones que no requieren ventana emergente persistente
    private fun procesarAccionSecundaria(accion: String, datos: kotlinx.serialization.json.JsonObject) {
        lifecycleScope.launch {
            try {
                Toast.makeText(this@ListaEmpleadosActivity, "Procesando...", Toast.LENGTH_SHORT).show()
                EmpleadoService.ejecutarAccion(accion, datos)
                cargarLista()
                Toast.makeText(this@ListaEmpleadosActivity, "¡Éxito!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@ListaEmpleadosActivity, obtenerMensajeError(e), Toast.LENGTH_LONG).show()
            }
        }
    }
}