-- 1. ACTIVAR RLS (El candado maestro)
ALTER TABLE hotel_schema.empleados ENABLE ROW LEVEL SECURITY;

-- 2. PERMISOS BÁSICOS (Grant)
GRANT USAGE ON SCHEMA hotel_schema TO anon, authenticated, service_role;
GRANT ALL ON ALL TABLES IN SCHEMA hotel_schema TO anon, authenticated, service_role;

-- 3. LIMPIEZA DE POLÍTICAS VIEJAS (Para evitar errores al actualizar)
DROP POLICY IF EXISTS "Solo jefes pueden ver la lista" ON hotel_schema.empleados;
DROP POLICY IF EXISTS "Solo jefes pueden modificar" ON hotel_schema.empleados;

-- 4. POLÍTICA DE LECTURA (SELECT) - "USING"
-- Supabase ejecuta esto CADA VEZ que alguien pide datos.
-- "auth.uid()" es el ID del usuario que está intentando leer.
CREATE POLICY "Solo jefes pueden ver la lista"
ON hotel_schema.empleados
FOR SELECT
TO authenticated
USING (
  -- Subconsulta: "Busca mi propio rol en la tabla. Si es admin/gerente, devuelvo TRUE"
  (SELECT rol FROM hotel_schema.empleados WHERE id = auth.uid()) IN ('admin', 'gerente')
);

-- 5. POLÍTICA DE ESCRITURA (INSERT/UPDATE/DELETE) - "WITH CHECK"
CREATE POLICY "Solo jefes pueden modificar"
ON hotel_schema.empleados
FOR ALL
TO authenticated
USING (
  -- Verifica si tengo permiso para ver la fila antes de tocarla
  (SELECT rol FROM hotel_schema.empleados WHERE id = auth.uid()) IN ('admin', 'gerente')
)
WITH CHECK (
  -- Verifica si los datos NUEVOS que estoy metiendo son válidos (opcional, aquí repetimos la regla de rol)
  (SELECT rol FROM hotel_schema.empleados WHERE id = auth.uid()) IN ('admin', 'gerente')
);