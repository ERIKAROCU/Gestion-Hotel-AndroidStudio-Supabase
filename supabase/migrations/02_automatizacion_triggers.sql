-- 1. FUNCIÓN PARA COPIAR USUARIO NUEVO
CREATE OR REPLACE FUNCTION public.handle_new_user_hotel() 
RETURNS trigger AS $$
BEGIN
  IF (new.raw_user_meta_data->>'app_origen') = 'hotel_manager' THEN
    INSERT INTO hotel_schema.empleados (id, email, nombres, apellidos, rol, activo)
    VALUES (
      new.id, 
      new.email,
      COALESCE(new.raw_user_meta_data->>'nombres', 'Sin Nombre'),
      COALESCE(new.raw_user_meta_data->>'apellidos', ''),
      COALESCE((new.raw_user_meta_data->>'rol')::hotel_schema.rol_empleado, 'recepcionista'),
      COALESCE((new.raw_user_meta_data->>'activo')::boolean, true)
    )
    ON CONFLICT (id) DO NOTHING;
  END IF;
  RETURN new;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 2. ACTIVAR EL TRIGGER
DROP TRIGGER IF EXISTS on_auth_user_created_hotel ON auth.users;
CREATE TRIGGER on_auth_user_created_hotel
  AFTER INSERT ON auth.users
  FOR EACH ROW EXECUTE PROCEDURE public.handle_new_user_hotel();