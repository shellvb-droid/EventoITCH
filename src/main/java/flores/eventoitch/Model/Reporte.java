package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;

// Un reporte: el tipo, las fechas y filtros que se usaron, quien lo genero y sus renglones.
// Al buscar, el reporte solo se muestra en pantalla; si el usuario le da "Guardar reporte",
// se guarda en la tabla "reporte" y sus renglones en la tabla "reportedetalle"
@Entity
@Table(name = "reporte")
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    private TipoReporte tipoReporte;

    // Rango de fechas que se busco
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;

    // Filtros opcionales (vacios si no se usaron)
    private String filtroEvento;
    private String filtroCategoria;
    private String filtroOrganizador;

    // Los filtros con palabras, por ejemplo "Del 01/11/2026 al 20/11/2026 (todos los eventos)"
    private String parametrosFiltro;

    private LocalDateTime fechaGeneracion;

    // Personas distintas que asistieron en el periodo (si una persona fue a dos eventos, cuenta una vez)
    private Integer personasDistintas = 0;

    // Quien lo genero (el organizador solo ve los suyos; el administrador, todos)
    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    // Relacion One to Many (lado inverso): un reporte tiene muchos renglones.
    // La llave foranea (idReporte) esta en el atributo "reporte" de ReporteDetalle
    @OneToMany(mappedBy = "reporte")
    private List<ReporteDetalle> detalles = new LinkedList<ReporteDetalle>();

    // totales
    // Suman la columna de todos los renglones (es el renglon "total" de la tabla)

    public int getTotalEventos() {
        int total = 0;
        for (ReporteDetalle detalle : detalles) {
            total += detalle.getEventos();
        }
        return total;
    }

    public int getTotalInscritos() {
        int total = 0;
        for (ReporteDetalle detalle : detalles) {
            total += detalle.getInscritos();
        }
        return total;
    }

    public int getTotalPersonas() {
        int total = 0;
        for (ReporteDetalle detalle : detalles) {
            total += detalle.getPersonas();
        }
        return total;
    }

    public int getTotalAsistencias() {
        int total = 0;
        for (ReporteDetalle detalle : detalles) {
            total += detalle.getAsistencias();
        }
        return total;
    }

    public int getTotalConstancias() {
        int total = 0;
        for (ReporteDetalle detalle : detalles) {
            total += detalle.getConstancias();
        }
        return total;
    }

    // columnas que se muestran

    // La columna "Eventos" solo tiene sentido cuando un renglon junta varios eventos
    public boolean isConEventos() {
        return tipoReporte == TipoReporte.PARTICIPACION_POR_CATEGORIA || tipoReporte == TipoReporte.EVENTOS_POR_ESTADO;
    }

    // La columna "Fechas y organizador" solo va en "Asistencia por evento"
    public boolean isConDescripcion() {
        return tipoReporte == TipoReporte.ASISTENCIA_POR_EVENTO;
    }

    // datos para la grafica
    // La grafica de barras necesita una lista con los nombres (eje de abajo) y una lista por cada serie de barras

    public List<String> getEtiquetas() {
        List<String> etiquetas = new LinkedList<String>();
        for (ReporteDetalle detalle : detalles) {
            etiquetas.add(detalle.getNombre());
        }
        return etiquetas;
    }

    public List<Integer> getListaPersonas() {
        List<Integer> lista = new LinkedList<Integer>();
        for (ReporteDetalle detalle : detalles) {
            lista.add(detalle.getPersonas());
        }
        return lista;
    }

    public List<Integer> getListaAsistencias() {
        List<Integer> lista = new LinkedList<Integer>();
        for (ReporteDetalle detalle : detalles) {
            lista.add(detalle.getAsistencias());
        }
        return lista;
    }

    public List<Integer> getListaEventos() {
        List<Integer> lista = new LinkedList<Integer>();
        for (ReporteDetalle detalle : detalles) {
            lista.add(detalle.getEventos());
        }
        return lista;
    }

    // En "Eventos por estado" la grafica cuenta eventos; en los demas, personas y asistencias
    public boolean isGraficaDeEventos() {
        return tipoReporte == TipoReporte.EVENTOS_POR_ESTADO;
    }

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public TipoReporte getTipoReporte() {
        return tipoReporte;
    }

    public void setTipoReporte(TipoReporte tipoReporte) {
        this.tipoReporte = tipoReporte;
    }

    public LocalDate getFechaDesde() {
        return fechaDesde;
    }

    public void setFechaDesde(LocalDate fechaDesde) {
        this.fechaDesde = fechaDesde;
    }

    public LocalDate getFechaHasta() {
        return fechaHasta;
    }

    public void setFechaHasta(LocalDate fechaHasta) {
        this.fechaHasta = fechaHasta;
    }

    public String getFiltroEvento() {
        return filtroEvento;
    }

    public void setFiltroEvento(String filtroEvento) {
        this.filtroEvento = filtroEvento;
    }

    public String getFiltroCategoria() {
        return filtroCategoria;
    }

    public void setFiltroCategoria(String filtroCategoria) {
        this.filtroCategoria = filtroCategoria;
    }

    public String getFiltroOrganizador() {
        return filtroOrganizador;
    }

    public void setFiltroOrganizador(String filtroOrganizador) {
        this.filtroOrganizador = filtroOrganizador;
    }

    public String getParametrosFiltro() {
        return parametrosFiltro;
    }

    public void setParametrosFiltro(String parametrosFiltro) {
        this.parametrosFiltro = parametrosFiltro;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
        this.fechaGeneracion = fechaGeneracion;
    }

    public Integer getPersonasDistintas() {
        return personasDistintas;
    }

    public void setPersonasDistintas(Integer personasDistintas) {
        this.personasDistintas = personasDistintas;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public List<ReporteDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<ReporteDetalle> detalles) {
        this.detalles = detalles;
    }

    @Override
    public String toString() {
        return "Reporte [id=" + id + ", tipoReporte=" + tipoReporte + ", parametrosFiltro=" + parametrosFiltro
                + ", fechaGeneracion=" + fechaGeneracion + ", usuario=" + (usuario != null ? usuario.getId() : null) + "]";
    }
}
