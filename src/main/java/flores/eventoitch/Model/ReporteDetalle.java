package flores.eventoitch.Model;

import jakarta.persistence.*;

// Un renglon de un reporte. Tabla "reportedetalle".
// Un reporte tiene muchos renglones y cada renglon es de un reporte (igual que Usuario y TipoUsuario).
// Segun el tipo de reporte, el renglon es un evento, una categoria, un estado o un tipo de usuario
@Entity
@Table(name = "reportedetalle")
public class ReporteDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Relacion Many to One: muchos renglones pertenecen a un reporte (llave foranea idReporte)
    @ManyToOne
    @JoinColumn(name = "idReporte")
    private Reporte reporte;

    // Lo que se esta contando: el titulo del evento, la categoria, el estado o el tipo de usuario
    private String nombre;

    // Solo en "Asistencia por evento": las fechas del evento y su organizador
    private String descripcion;

    // Cuantos eventos entran en el renglon (en "Asistencia por evento" siempre es 1)
    private Integer eventos = 0;

    // Personas con la inscripcion confirmada (estado INSCRITO)
    private Integer inscritos = 0;

    // Personas que asistieron al menos un dia dentro del rango de fechas
    private Integer personas = 0;

    // Registros de asistencia dentro del rango (uno por persona por cada dia que fue)
    private Integer asistencias = 0;

    // Constancias que ya se generaron
    private Integer constancias = 0;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Reporte getReporte() {
        return reporte;
    }

    public void setReporte(Reporte reporte) {
        this.reporte = reporte;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getEventos() {
        return eventos;
    }

    public void setEventos(Integer eventos) {
        this.eventos = eventos;
    }

    public Integer getInscritos() {
        return inscritos;
    }

    public void setInscritos(Integer inscritos) {
        this.inscritos = inscritos;
    }

    public Integer getPersonas() {
        return personas;
    }

    public void setPersonas(Integer personas) {
        this.personas = personas;
    }

    public Integer getAsistencias() {
        return asistencias;
    }

    public void setAsistencias(Integer asistencias) {
        this.asistencias = asistencias;
    }

    public Integer getConstancias() {
        return constancias;
    }

    public void setConstancias(Integer constancias) {
        this.constancias = constancias;
    }

    @Override
    public String toString() {
        return "ReporteDetalle [id=" + id + ", nombre=" + nombre + ", eventos=" + eventos + ", inscritos=" + inscritos
                + ", personas=" + personas + ", asistencias=" + asistencias + ", constancias=" + constancias + "]";
    }
}
