package flores.eventoitch.Model;

// Estados posibles de una inscripcion.
// Se guardan como texto en la BD gracias a @Enumerated(EnumType.string)
public enum EstadoInscripcion {
    INSCRITO,         // alcanzo lugar dentro del cupo del evento
    CANCELADO,        // el participante se dio de baja (o se cancelo el evento)
    EN_LISTA_ESPERA,  // no alcanzo lugar todavia; entra si alguien se da de baja
    SIN_CUPO,         // el evento ya empezo y nunca se libero un lugar para el
    SOLICITADA,       // docente, invitado u organizador que pidio entrar; espera que lo acepten
    RECHAZADA         // el organizador o el administrador rechazo la solicitud (puede volver a pedirla)
}
