// Aquí centralizamos TODOS los textos de la app.
// Si mañana quieres traducir la app a Inglés, solo cambias este archivo.

export const MENSAJES = {
  EXITO: {
    CREADO: "Empleado registrado exitosamente.",
    EDITADO: "Datos actualizados correctamente.",
    ELIMINADO: "El empleado ha sido eliminado del sistema.",
    ESTADO_CAMBIADO: "Estado del empleado actualizado."
  },
  ERROR: {
    NO_AUTORIZADO: "No tienes permisos para realizar esta acción.",
    MISMO_USUARIO_ROL: "No puedes cambiar tu propio rol. Solicítalo a otro administrador.",
    MISMO_USUARIO_ESTADO: "No puedes desactivar tu propia cuenta.",
    MISMO_USUARIO_ELIMINAR: "¡Acción denegada! No puedes auto-eliminarte.",
    DATOS_INCOMPLETOS: "Faltan datos obligatorios.",
    GENERICO: "Ocurrió un error interno en el servidor."
  }
}