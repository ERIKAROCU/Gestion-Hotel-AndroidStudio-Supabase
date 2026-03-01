-- 1. ESQUEMA Y TIPOS
CREATE SCHEMA IF NOT EXISTS hotel_schema;

DO $$ BEGIN
    CREATE TYPE hotel_schema.rol_empleado AS ENUM ('admin', 'recepcionista', 'limpieza', 'gerente');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 2. TABLA PRINCIPAL
CREATE TABLE IF NOT EXISTS hotel_schema.empleados (
    id uuid REFERENCES auth.users(id) ON DELETE CASCADE PRIMARY KEY,
    created_at timestamp with time zone default timezone('utc'::text, now()) not null
);

-- 3. COLUMNAS (Migraciones)
ALTER TABLE hotel_schema.empleados ADD COLUMN IF NOT EXISTS nombres text;
ALTER TABLE hotel_schema.empleados ADD COLUMN IF NOT EXISTS apellidos text;
ALTER TABLE hotel_schema.empleados ADD COLUMN IF NOT EXISTS email text;
ALTER TABLE hotel_schema.empleados ADD COLUMN IF NOT EXISTS rol hotel_schema.rol_empleado default 'recepcionista';
ALTER TABLE hotel_schema.empleados ADD COLUMN IF NOT EXISTS activo boolean default true;