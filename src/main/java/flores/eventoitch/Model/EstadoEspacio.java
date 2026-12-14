package flores.eventoitch.Model;

// Indica si el espacio se puede usar o esta en reparacion.
// Un espacio en MANTENIMIENTO no aparece al registrar eventos ni se puede agendar
public enum EstadoEspacio {
    DISPONIBLE,
    MANTENIMIENTO
}
