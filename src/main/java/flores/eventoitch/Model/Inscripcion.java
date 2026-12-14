package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Registro de una persona a un evento. Tabla "inscripcion".
// El orden de llegada (fechaInscripcion) decide quien queda INSCRITO
// y quien queda EN_LISTA_ESPERA cuando ya no hay cupo
@Entity
@Table(name = "inscripcion")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Muchas inscripciones -> un evento
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Muchas inscripciones -> un usuario (estudiante, docente o invitado).
    // Se llama "estudiante" como en el documento del proyecto
    @ManyToOne
    @JoinColumn(name = "idEstudiante")
    private Usuario estudiante;

    // Fecha y hora exactas (con segundos) en que se inscribio.
    // Con esto se sabe quien llego primero
    private LocalDateTime fechaInscripcion;

    @Enumerated(EnumType.STRING)
    private EstadoInscripcion estado;

    // Para no mandar dos veces el recordatorio de un dia antes
    private Boolean recordatorioEnviado = false;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Evento getEvento() {
        return evento;
    }

    public void setEvento(Evento evento) {
        this.evento = evento;
    }

    public Usuario getEstudiante() {
        return estudiante;
    }

    public void setEstudiante(Usuario estudiante) {
        this.estudiante = estudiante;
    }

    public LocalDateTime getFechaInscripcion() {
        return fechaInscripcion;
    }

    public void setFechaInscripcion(LocalDateTime fechaInscripcion) {
        this.fechaInscripcion = fechaInscripcion;
    }

    public EstadoInscripcion getEstado() {
        return estado;
    }

    public void setEstado(EstadoInscripcion estado) {
        this.estado = estado;
    }

    public Boolean getRecordatorioEnviado() {
        return recordatorioEnviado;
    }

    public void setRecordatorioEnviado(Boolean recordatorioEnviado) {
        this.recordatorioEnviado = recordatorioEnviado;
    }

    @Override
    public String toString() {
        return "Inscripcion [id=" + id + ", evento=" + (evento != null ? evento.getId() : null)
                + ", estudiante=" + (estudiante != null ? estudiante.getId() : null)
                + ", fechaInscripcion=" + fechaInscripcion + ", estado=" + estado + "]";
    }
}
