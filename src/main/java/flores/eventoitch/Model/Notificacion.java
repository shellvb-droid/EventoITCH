package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Aviso para un usuario: inscripcion, lista de espera, cambios del evento,
// recordatorios, constancias... Se ven dentro del sistema. Tabla "notificacion"
@Entity
@Table(name = "notificacion")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // A quien va dirigida
    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    private String titulo;

    // length = 500 porque algunos mensajes pasan de 255 letras
    @Column(length = 500)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    private TipoNotificacion tipo = TipoNotificacion.SISTEMA;

    private LocalDateTime fechaEnvio;

    private Boolean leido = false;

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

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public TipoNotificacion getTipo() {
        return tipo;
    }

    public void setTipo(TipoNotificacion tipo) {
        this.tipo = tipo;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public Boolean getLeido() {
        return leido;
    }

    public void setLeido(Boolean leido) {
        this.leido = leido;
    }

    @Override
    public String toString() {
        return "Notificacion [id=" + id + ", usuario=" + (usuario != null ? usuario.getId() : null)
                + ", titulo=" + titulo + ", tipo=" + tipo + ", fechaEnvio=" + fechaEnvio + ", leido=" + leido + "]";
    }
}
