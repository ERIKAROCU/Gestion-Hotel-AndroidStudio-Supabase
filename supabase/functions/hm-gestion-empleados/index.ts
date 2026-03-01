import { serve } from "https://deno.land/std@0.168.0/http/server.ts"
import { createClient } from "https://esm.sh/@supabase/supabase-js@2"

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: corsHeaders })

  try {
    const body = await req.json()
    const { action, ...datos } = body

    // INICIALIZACIÓN DE CLIENTES SUPABASE
    const supabaseAdmin = createClient(
      Deno.env.get('SUPABASE_URL') ?? '',
      Deno.env.get('SERVICE_ROLE_KEY') ?? ''
    )
    
    const supabaseUser = createClient(
        Deno.env.get('SUPABASE_URL') ?? '',
        Deno.env.get('SUPABASE_ANON_KEY') ?? '',
        { global: { headers: { Authorization: req.headers.get('Authorization')! } } }
    )
    
    // Identificación del usuario que realiza la petición
    const { data: { user: usuarioLlamante } } = await supabaseUser.auth.getUser()
    if (!usuarioLlamante) throw new Error("Usuario no autenticado")
    
    const rolLlamante = usuarioLlamante.user_metadata?.rol || 'recepcionista'

    // VALIDACIÓN MANUAL DE DATOS ÚNICOS
    if (action === 'crear' || action === 'editar') {
        
        // Verificación de Documento
        if (datos.documento_nro) {
            let queryDoc = supabaseAdmin.schema('hotel_schema').from('empleados')
                .select('id').eq('documento_nro', datos.documento_nro)
            if (action === 'editar' && datos.id) queryDoc = queryDoc.neq('id', datos.id)
            
            const { data: docDuplicado } = await queryDoc.maybeSingle()
            if (docDuplicado) throw new Error("ERROR_DOCUMENTO")
        }

        // Verificación de Correo
        if (datos.email) {
            let queryMail = supabaseAdmin.schema('hotel_schema').from('empleados')
                .select('id').eq('email', datos.email)
            if (action === 'editar' && datos.id) queryMail = queryMail.neq('id', datos.id)
            
            const { data: mailDuplicado } = await queryMail.maybeSingle()
            if (mailDuplicado) throw new Error("ERROR_CORREO")
        }
    }

    // ENRUTADOR DE ACCIONES (SWITCH)
    let result;

    switch (action) {
      case 'listar':
        let query = supabaseAdmin.schema('hotel_schema').from('empleados')
            .select('*', { count: 'exact' })
            .neq('id', usuarioLlamante.id)
            .order('created_at', { ascending: false })
            
        // Regla: Gerente no ve administradores
        if (rolLlamante === 'gerente') { query = query.neq('rol', 'admin') }
            
        const { data: lista, error: errListar } = await query
        if (errListar) throw errListar
        result = lista
        break;

      case 'crear':
        // Regla: Gerente no crea administradores
        if (rolLlamante === 'gerente' && datos.rol === 'admin') throw new Error("Acceso denegado: Solo un Admin puede crear otro Admin.")

        const { email, password, nombres, apellidos, rol, documento_nro } = datos
        
        // Estandarización a mayúsculas
        const nombresMayus = nombres ? String(nombres).trim().toUpperCase() : '';
        const apellidosMayus = apellidos ? String(apellidos).trim().toUpperCase() : '';

        const { data: nuevoUser, error: errCrear } = await supabaseAdmin.auth.admin.createUser({
          email, password, email_confirm: true,
          user_metadata: { app_origen: 'hotel_manager', nombres: nombresMayus, apellidos: apellidosMayus, rol, documento_nro, activo: true }
        })
        if (errCrear) throw errCrear
        result = { message: "Empleado creado", id: nuevoUser.user.id }
        break;

      case 'editar':
        // Regla: No auto-editar privilegios
        if (usuarioLlamante.id === datos.id) {
             if (datos.rol || datos.activo !== undefined) throw new Error("No puedes cambiar tu propio rol o estado.")
        }

        // Regla: Gerente no edita administradores
        if (rolLlamante === 'gerente') {
            const { data: targetUser } = await supabaseAdmin.auth.admin.getUserById(datos.id)
            const targetRol = targetUser?.user?.user_metadata?.rol
            if (targetRol === 'admin' || datos.rol === 'admin') throw new Error("Acceso denegado: No tienes permisos para gestionar administradores.")
        }

        // Estandarización a mayúsculas
        const updateData: any = {
            email: datos.email,
            user_metadata: { 
                nombres: datos.nombres ? String(datos.nombres).trim().toUpperCase() : '', 
                apellidos: datos.apellidos ? String(datos.apellidos).trim().toUpperCase() : '' 
            }
        }
        
        if (datos.documento_nro) updateData.user_metadata.documento_nro = datos.documento_nro 
        if (datos.rol) updateData.user_metadata.rol = datos.rol
        if (datos.password) updateData.password = datos.password

        const { error: errEdit } = await supabaseAdmin.auth.admin.updateUserById(datos.id, updateData)
        if (errEdit) throw errEdit
        result = { message: "Empleado actualizado" }
        break;

      case 'cambiar_estado':
         // Regla: No auto-desactivar cuenta
         if (usuarioLlamante.id === datos.id) throw new Error("No puedes desactivar tu propia cuenta.")
         
         const { error: errEstado } = await supabaseAdmin.auth.admin.updateUserById(datos.id, { user_metadata: { activo: datos.activo } })
         if (errEstado) throw errEstado
         if (datos.activo === false) await supabaseAdmin.auth.admin.signOut(datos.id)
         result = { message: "Estado actualizado" }
         break;

      case 'eliminar':
        // Regla: No auto-eliminar cuenta
        if (usuarioLlamante.id === datos.id) throw new Error("No puedes auto-eliminarte.")
        
        const { error: errDel } = await supabaseAdmin.auth.admin.deleteUser(datos.id)
        if (errDel) throw errDel
        result = { message: "Empleado eliminado" }
        break;

      default:
        throw new Error(`Acción '${action}' no válida.`)
    }

    return new Response(JSON.stringify(result), { headers: { ...corsHeaders, "Content-Type": "application/json" }, status: 200 })

  } catch (error: any) {
    // TRADUCTOR DE ERRORES AL FRONTEND
    let rawMsg = String(error.message || error).toUpperCase();
    let codigoError = "ERROR_DESCONOCIDO";

    if (rawMsg.includes('ERROR_DOCUMENTO')) {
        codigoError = "ERROR_DOCUMENTO";
    } 
    else if (rawMsg.includes('ERROR_CORREO') || rawMsg.includes('EMAIL') || rawMsg.includes('REGISTERED')) {
        codigoError = "ERROR_CORREO";
    } 
    else {
        codigoError = error.message; 
    }

    return new Response(JSON.stringify({ error: codigoError }), { headers: { ...corsHeaders, "Content-Type": "application/json" }, status: 400 })
  }
})