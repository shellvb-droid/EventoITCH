package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Codigo QR de acceso. Cada inscripcion tiene un QR distinto por cada dia del evento,
// y cada uno solo sirve una vez (fueUsado). Tabla "codigoqr"
@Entity
@Table(name = "codigoqr")
public class CodigoQR {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "idInscripcion")
    private Inscripcion inscripcion;

    // Dia del evento para el que sirve este QR
    private LocalDate fechaValida;

    // Codigo cifrado con SHA-256 (64 caracteres). Es lo que va dentro del QR
    @Column(unique = true)
    private String codigoHash;

    // La imagen PNG del QR convertida a texto Base64.
    // @Lob porque el texto es largo; en MySQL se crea como longtext
    @Lob
    private String qrImagenBase64;

    private LocalDateTime fechaGeneracion;

    // Ultimo momento en que sirve: la hora de fin de ese dia
    private LocalDateTime fechaExpiracion;

    private Boolean fueUsado = false;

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

    public LocalDate getFechaValida() {
        return fechaValida;
    }

    public void setFechaValida(LocalDate fechaValida) {
        this.fechaValida = fechaValida;
    }

    public String getCodigoHash() {
        return codigoHash;
    }

    public void setCodigoHash(String codigoHash) {
        this.codigoHash = codigoHash;
    }

    public String getQrImagenBase64() {
        return qrImagenBase64;
    }

    public void setQrImagenBase64(String qrImagenBase64) {
        this.qrImagenBase64 = qrImagenBase64;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    public LocalDateTime getFechaExpiracion() {
        return fechaExpiracion;
    }

    public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
        this.fechaExpiracion = fechaExpiracion;
    }

    public Boolean getFueUsado() {
        return fueUsado;
    }

    public void setFueUsado(Boolean fueUsado) {
        this.fueUsado = fueUsado;
    }

    // No imprimo la imagen porque es un texto enorme
    @Override
    public String toString() {
        return "CodigoQR [id=" + id + ", inscripcion=" + (inscripcion != null ? inscripcion.getId() : null)
                + ", fechaValida=" + fechaValida + ", codigoHash=" + codigoHash
                + ", fechaExpiracion=" + fechaExpiracion + ", fueUsado=" + fueUsado + "]";
    }
}
