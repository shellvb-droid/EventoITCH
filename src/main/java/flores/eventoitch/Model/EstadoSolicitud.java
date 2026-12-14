package flores.eventoitch.Model;

// Estados de una solicitud para ser organizador
public enum EstadoSolicitud {
    PENDIENTE,   // el administrador todavia no la revisa
    ACEPTADA,    // el administrador la acepto: el usuario ya es organizador
    RECHAZADA    // el administrador la rechazo (puede volver a solicitar)
}
