package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Constancia de participacion en PDF. Solo se genera para quien asistio todos los dias
// del evento, y cuando el evento ya esta FINALIZADO. Tabla "constancia"
@Entity
@Table(name = "constancia")
public class Constancia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "idEstudiante")
    private Usuario estudiante;

    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Folio irrepetible, por ejemplo ITCH-2026-00001
    @Column(unique = true)
    private String folioUnico;

    private LocalDateTime fechaEmision;

    // Nombre del archivo PDF dentro de la carpeta de constancias
    private String urlDocumentoPDF;

    // Nombre de la plantilla con la que se armo el PDF (por ahora solo hay una)
    private String plantillaUsada;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Usuario getEstudiante() {
        return estudiante;
    }

    public void setEstudiante(Usuario estudiante) {
        this.estudiante = estudiante;
    }

    public Evento getEvento() {
        return evento;
    }

    public void setEvento(Evento evento) {
        this.evento = evento;
    }

    public String getFolioUnico() {
        return folioUnico;
    }

    public void setFolioUnico(String folioUnico) {
        this.folioUnico = folioUnico;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public String getUrlDocumentoPDF() {
        return urlDocumentoPDF;
    }

    public void setUrlDocumentoPDF(String urlDocumentoPDF) {
        this.urlDocumentoPDF = urlDocumentoPDF;
    }

    public String getPlantillaUsada() {
        return plantillaUsada;
    }

    public void setPlantillaUsada(String plantillaUsada) {
        this.plantillaUsada = plantillaUsada;
    }

    @Override
    public String toString() {
        return "Constancia [id=" + id + ", estudiante=" + (estudiante != null ? estudiante.getId() : null)
                + ", evento=" + (evento != null ? evento.getId() : null) + ", folioUnico=" + folioUnico
                + ", fechaEmision=" + fechaEmision + ", urlDocumentoPDF=" + urlDocumentoPDF + "]";
    }
}
