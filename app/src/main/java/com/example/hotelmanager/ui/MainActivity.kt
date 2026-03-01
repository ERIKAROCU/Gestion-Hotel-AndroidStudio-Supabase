package com.example.hotelmanager.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.View
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.hotelmanager.R
import com.example.hotelmanager.data.EmpleadoService
import com.example.hotelmanager.data.SupabaseClient
import com.example.hotelmanager.ui.admin.ListaEmpleadosActivity
import com.example.hotelmanager.ui.auth.LoginActivity
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class MainActivity : AppCompatActivity() {

    private lateinit var tvBienvenida: TextView
    private lateinit var tvRol: TextView
    private lateinit var btnMenu: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvBienvenida = findViewById(R.id.tvBienvenida)
        tvRol = findViewById(R.id.tvRolUsuario)
        btnMenu = findViewById(R.id.btnMenuHamburguesa)

        configurarInterfaz()
    }

    override fun onResume() {
        super.onResume()
        verificarEstadoCuenta()

        // ¡LA MAGIA DE LA CACHÉ ESTÁ AQUÍ!
        // Le decimos que espere a actualizar la sesión antes de mostrar los datos.
        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.refreshCurrentSession()
            } catch (e: Exception) {
                // Si no hay internet, ignoramos el error
            }
            // Ahora sí, cargamos los datos ya actualizados
            cargarDatosUsuario()
        }
    }

    private fun verificarEstadoCuenta() {
        lifecycleScope.launch {
            try {
                val usuario = SupabaseClient.client.auth.currentUserOrNull()
                if (usuario == null) {
                    cerrarSesionLocal()
                    return@launch
                }
                val estaActivo = EmpleadoService.obtenerEstado(usuario.id)
                if (!estaActivo) {
                    Toast.makeText(this@MainActivity, "Tu acceso ha sido revocado", Toast.LENGTH_LONG).show()
                    cerrarSesionLocal()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun cargarDatosUsuario() {
        val usuario = SupabaseClient.client.auth.currentUserOrNull()
        val rol = usuario?.userMetadata?.get("rol")?.jsonPrimitive?.contentOrNull ?: "empleado"
        val nombre = usuario?.userMetadata?.get("nombres")?.jsonPrimitive?.contentOrNull ?: "Usuario"

        tvBienvenida.text = "Hola, $nombre"
        tvRol.text = rol
    }

    private fun configurarInterfaz() {
        cargarDatosUsuario()

        btnMenu.setOnClickListener { view ->
            mostrarMenuDesplegable(view)
        }

        val usuario = SupabaseClient.client.auth.currentUserOrNull()
        val rol = usuario?.userMetadata?.get("rol")?.jsonPrimitive?.contentOrNull ?: "empleado"
        val cardEmpleados = findViewById<CardView>(R.id.cardEmpleados)

        if (rol == "admin" || rol == "gerente") {
            cardEmpleados.visibility = View.VISIBLE
            cardEmpleados.setOnClickListener {
                startActivity(Intent(this, ListaEmpleadosActivity::class.java))
            }
        } else {
            cardEmpleados.visibility = View.GONE
        }
    }

    private fun mostrarMenuDesplegable(view: View) {
        val popup = PopupMenu(this, view)

        popup.menu.add(Menu.NONE, 1, 1, "Mi Perfil")
        popup.menu.add(Menu.NONE, 2, 2, "Opciones")
        popup.menu.add(Menu.NONE, 3, 3, "Cerrar Sesión")

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> startActivity(Intent(this, PerfilActivity::class.java)) // <-- ABRIMOS LA NUEVA PANTALLA
                2 -> Toast.makeText(this, "Módulo de opciones en desarrollo", Toast.LENGTH_SHORT).show()
                3 -> cerrarSesionLocal()
            }
            true
        }
        popup.show()
    }

    private fun cerrarSesionLocal() {
        lifecycleScope.launch {
            SupabaseClient.client.auth.signOut()
            startActivity(Intent(this@MainActivity, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }
}