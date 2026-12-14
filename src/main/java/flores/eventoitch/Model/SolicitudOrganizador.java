package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Un estudiante o un docente le pide al administrador ser organizador
// (por ejemplo, para organizar un torneo). Tabla "solicitudorganizador"
@Entity
@Table(name = "solicitudorganizador")
public class SolicitudOrganizador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Muchas solicitudes -> un usuario (el que pide ser organizador)
    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    // Que evento quiere organizar y por que (lo escribe el usuario)
    @Column(length = 500)
    private String motivo;

    private LocalDateTime fechaSolicitud;

    // Toda solicitud nueva nace PENDIENTE
    @Enumerated(EnumType.STRING)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    // Cuando el administrador la acepto o la rechazo
    private LocalDateTime fechaRespuesta;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitud estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaRespuesta() {
        return fechaRespuesta;
    }

    public void setFechaRespuesta(LocalDateTime fechaRespuesta) {
        this.fechaRespuesta = fechaRespuesta;
    }

    @Override
    public String toString() {
        return "SolicitudOrganizador [id=" + id + ", usuario=" + (usuario != null ? usuario.getId() : null)
                + ", motivo=" + motivo + ", fechaSolicitud=" + fechaSolicitud + ", estado=" + estado
                + ", fechaRespuesta=" + fechaRespuesta + "]";
    }
}
