package flores.eventoitch.Model;

// Los 4 reportes que se pueden generar en el modulo de Reportes
public enum TipoReporte {
    ASISTENCIA_POR_EVENTO,            // cuantos asistieron a cada evento entre dos fechas (el principal)
    PARTICIPACION_POR_CATEGORIA,      // cuantos eventos y participantes tuvo cada categoria
    EVENTOS_POR_ESTADO,               // cuantos eventos hay programados, cancelados, finalizados...
    PARTICIPACION_POR_TIPO_USUARIO;   // cuantos estudiantes, docentes e invitados participaron

    // Nombre para mostrar en la pagina y en el PDF. "this" es el valor del enum que llama al metodo
    public String getTitulo() {
        if (this == ASISTENCIA_POR_EVENTO) {
            return "Asistencia por evento";
        }
        if (this == PARTICIPACION_POR_CATEGORIA) {
            return "Participación por categoría";
        }
        if (this == EVENTOS_POR_ESTADO) {
            return "Eventos por estado";
        }
        return "Participación por tipo de usuario";
    }

    // Encabezado de la primera columna de la tabla (lo que representa cada renglon)
    public String getColumna() {
        if (this == ASISTENCIA_POR_EVENTO) {
            return "Evento";
        }
        if (this == PARTICIPACION_POR_CATEGORIA) {
            return "Categoría";
        }
        if (this == EVENTOS_POR_ESTADO) {
            return "Estado";
        }
        return "Tipo de usuario";
    }
}
