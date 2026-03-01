package com.example.hotelmanager.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hotelmanager.R
import com.example.hotelmanager.data.SupabaseClient
import com.example.hotelmanager.ui.MainActivity
import com.example.hotelmanager.ui.admin.ListaEmpleadosActivity

// --- CORRECCIÓN AQUÍ: Cambiamos 'gotrue' por 'auth' ---
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        lifecycleScope.launch {
            // Aquí también usamos .auth (ahora funcionará gracias al import de arriba)
            val session = SupabaseClient.client.auth.currentSessionOrNull()
            if (session != null) {
                irAlMenuPrincipal()
            }
        }

        val etEmail = findViewById<EditText>(R.id.etLoginEmail)
        val etPass = findViewById<EditText>(R.id.etLoginPass)
        val btnIngresar = findViewById<Button>(R.id.btnLogin)

        btnIngresar.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPass.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                iniciarSesion(email, password)
            } else {
                Toast.makeText(this, "Completa los datos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun iniciarSesion(email: String, pass: String) {
        lifecycleScope.launch {
            try {
                Toast.makeText(this@LoginActivity, "Verificando...", Toast.LENGTH_SHORT).show()

                // Corrección: signInWith(Email) ahora funciona con los imports nuevos
                SupabaseClient.client.auth.signInWith(Email) {
                    this.email = email
                    this.password = pass
                }

                // Filtro de estado para usuarios
                val usuario = SupabaseClient.client.auth.currentUserOrNull()

                // Leemos si está activo (Si no tiene el dato, asumimos true por si acaso)
                val esActivo = usuario?.userMetadata?.get("activo")?.jsonPrimitive?.booleanOrNull ?: true

                if (!esActivo) {
                    // SI NO ESTÁ ACTIVO: LO SACAMOS INMEDIATAMENTE
                    SupabaseClient.client.auth.signOut()
                    throw Exception("Tu cuenta ha sido desactivada. Contacta al Gerente.")
                }

                Toast.makeText(this@LoginActivity, "¡Bienvenido!", Toast.LENGTH_SHORT).show()
                irAlMenuPrincipal()

            } catch (e: Exception) {
                e.printStackTrace()
                // Mensaje de error más amigable para el usuario
                Toast.makeText(this@LoginActivity, "Error: Usuario o contraseña incorrectos", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun irAlMenuPrincipal() {
        // CAMBIO: Ahora vamos a MainActivity, no a ListaEmpleados
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}