// Encabezados estándar para CORS (para que Android no se queje)
export const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

// Función para responder ÉXITO (200)
export function respuestaExito(datos: any = { message: "Ok" }) {
  return new Response(JSON.stringify(datos), {
    headers: { ...corsHeaders, "Content-Type": "application/json" },
    status: 200
  })
}

// Función para responder ERROR (400)
// Nota: Enviamos el mensaje en el campo "error" o "description" para que Android lo lea bien
export function respuestaError(mensaje: string, status = 400) {
  return new Response(JSON.stringify({ error: mensaje, description: mensaje }), {
    headers: { ...corsHeaders, "Content-Type": "application/json" },
    status: status
  })
}