package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Una asistencia es la entrada de un participante a un dia del evento.
// Si el evento dura 4 dias, el participante necesita 4 asistencias para su constancia.
// Tabla "asistencia"
@Entity
@Table(name = "asistencia")
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "idInscripcion")
    private Inscripcion inscripcion;

    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    @ManyToOne
    @JoinColumn(name = "idEstudiante")
    private Usuario estudiante;

    // Dia y hora en que entro
    private LocalDateTime fechaHoraEntrada;

    // QR o MANUAL
    @Enumerated(EnumType.STRING)
    private MetodoValidacion metodoValidacion;

    private Boolean asistio = true;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public void setInscripcion(Inscripcion inscripcion) {
        this.inscripcion = inscripcion;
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

    public LocalDateTime getFechaHoraEntrada() {
        return fechaHoraEntrada;
    }

    public void setFechaHoraEntrada(LocalDateTime fechaHoraEntrada) {
        this.fechaHoraEntrada = fechaHoraEntrada;
    }

    public MetodoValidacion getMetodoValidacion() {
        return metodoValidacion;
    }

    public void setMetodoValidacion(MetodoValidacion metodoValidacion) {
        this.metodoValidacion = metodoValidacion;
    }

    public Boolean getAsistio() {
        return asistio;
    }

    public void setAsistio(Boolean asistio) {
        this.asistio = asistio;
    }

    @Override
    public String toString() {
        return "Asistencia [id=" + id + ", inscripcion=" + (inscripcion != null ? inscripcion.getId() : null)
                + ", fechaHoraEntrada=" + fechaHoraEntrada + ", metodoValidacion=" + metodoValidacion
                + ", asistio=" + asistio + "]";
    }
}
