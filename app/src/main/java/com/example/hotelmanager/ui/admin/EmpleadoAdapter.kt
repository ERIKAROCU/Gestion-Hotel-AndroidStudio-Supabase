package com.example.hotelmanager.ui.admin

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.hotelmanager.R
import com.example.hotelmanager.model.Empleado

class EmpleadoAdapter(
    private val lista: List<Empleado>,
    private val miId: String, // Recibimos tu ID para saber quién eres
    private val onEditarClick: (Empleado) -> Unit,
    private val onEstadoClick: (Empleado) -> Unit,
    private val onEliminarClick: (Empleado) -> Unit
) : RecyclerView.Adapter<EmpleadoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNombre: TextView = view.findViewById(R.id.tvNombreCompleto)
        val tvRol: TextView = view.findViewById(R.id.tvRol)
        val tvEmail: TextView = view.findViewById(R.id.tvEmail)
        val btnEditar: ImageButton = view.findViewById(R.id.btnEditar)
        val btnEstado: ImageButton = view.findViewById(R.id.btnEstado)
        val btnEliminar: ImageButton = view.findViewById(R.id.btnEliminar)
        val viewEstado: View = view.findViewById(R.id.viewEstado)
        val root: View = view
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_empleado, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = lista[position]
        val soyYo = (item.id == miId)

        // 1. TEXTOS BÁSICOS
        holder.tvEmail.text = item.email ?: "Sin Email"
        holder.tvRol.text = item.rol.uppercase()

        // 2. LÓGICA DE IDENTIDAD
        if (soyYo) {
            holder.tvNombre.text = "${item.nombres} ${item.apellidos} (TÚ)"
            holder.tvNombre.setTextColor(Color.BLUE) // Azul para destacarte

            // Si soy yo, oculto botones destructivos pero mantengo el espacio
            holder.btnEstado.visibility = View.GONE
            holder.btnEliminar.visibility = View.GONE
            holder.btnEditar.visibility = View.VISIBLE
        } else {
            holder.tvNombre.text = "${item.nombres} ${item.apellidos}"
            holder.tvNombre.setTextColor(Color.BLACK)

            holder.btnEstado.visibility = View.VISIBLE
            holder.btnEliminar.visibility = View.VISIBLE
            holder.btnEditar.visibility = View.VISIBLE
        }

        // 3. ESTADO (ACTIVO / INACTIVO)
        if (item.activo) {
            holder.root.alpha = 1.0f
            holder.viewEstado.setBackgroundColor(Color.parseColor("#4CAF50")) // Verde

            // El botón muestra "Bloquear" (Candado rojo)
            holder.btnEstado.setImageResource(android.R.drawable.ic_lock_power_off)
            holder.btnEstado.setColorFilter(Color.RED)
        } else {
            holder.root.alpha = 0.6f // Un poco transparente para indicar inactivo
            holder.viewEstado.setBackgroundColor(Color.RED) // Rojo

            // El botón muestra "Activar" (Check verde)
            holder.btnEstado.setImageResource(android.R.drawable.ic_input_add)
            holder.btnEstado.setColorFilter(Color.GREEN)
        }

        // 4. CLICKS
        holder.btnEditar.setOnClickListener { onEditarClick(item) }

        // Solo permitimos clicks si NO soy yo (seguridad extra visual)
        if (!soyYo) {
            holder.btnEstado.setOnClickListener { onEstadoClick(item) }
            holder.btnEliminar.setOnClickListener { onEliminarClick(item) }
        }
    }

    override fun getItemCount() = lista.size
}