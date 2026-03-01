import { serve } from "https://deno.land/std@0.168.0/http/server.ts"

const corsHeaders = {
'Access-Control-Allow-Origin': '*',
'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

serve(async (req) => {
if (req.method === 'OPTIONS') return new Response('ok', { headers: corsHeaders })

try {
const { tipo, documento } = await req.json()
const token = Deno.env.get('APISPERU_TOKEN')

if (!token) throw new Error("Falta el Token de API en el servidor")

let url = ""
if (tipo === 'dni') {
    url = `https://dniruc.apisperu.com/api/v1/dni/${documento}?token=${token}`
} else if (tipo === 'ruc') {
    url = `https://dniruc.apisperu.com/api/v1/ruc/${documento}?token=${token}`
}

const apiResponse = await fetch(url)
if (!apiResponse.ok) throw new Error("Documento no encontrado o no registrado")

const data = await apiResponse.json()
let resultado = {}

if (tipo === 'dni') {
    resultado = {
        nombres: data.nombres,
        apellidos: `${data.apellidoPaterno} ${data.apellidoMaterno}`.trim(), 
        documento: data.dni
    }
} else { 
    resultado = {
        nombres: data.razonSocial, 
        apellidos: "",             
        documento: data.ruc
    }
}

return new Response(JSON.stringify(resultado), {
  headers: { ...corsHeaders, "Content-Type": "application/json" },
  status: 200
})
} catch (error: any) {
return new Response(JSON.stringify({ error: error.message }), {
headers: { ...corsHeaders, "Content-Type": "application/json" },
status: 400
})
}
})