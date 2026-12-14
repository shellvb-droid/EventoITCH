package flores.eventoitch.Model;

// Los 7 estados por los que puede pasar un evento.
// Todo evento nace PROGRAMADO; los demas se eligen al editarlo
public enum EstadoEvento {
    PROGRAMADO,
    EN_RIESGO,        // por ejemplo, si el clima amenaza un evento al aire libre
    MANTENIDO,        // estaba en riesgo, pero se decidio hacerlo de todos modos
    REPROGRAMADO,     // se movio a otra fecha
    CAMBIO_UBICACION, // se movio a otro espacio
    CANCELADO,        // al cancelarlo, sus horarios de la agenda liberan el espacio
    FINALIZADO
}
