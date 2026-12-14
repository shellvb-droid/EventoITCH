package flores.eventoitch.Model;

import jakarta.persistence.*;

// Un espacio es un lugar del instituto donde se puede hacer un evento.
// Se guarda en la tabla "espacio"
@Entity
@Table(name = "espacio")
public class Espacio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Ejemplos: Auditorio principal, Cancha de futbol, Lab. de Computo 1
    private String nombre;

    // Aqui solo va el nombre del archivo de la foto; la imagen vive en la carpeta de imagenes.
    // Si no se sube ninguna, se queda con la imagen por defecto
    private String fotoLugar = "noImagen.jpg";

    // EnumType.string guarda el texto (AULA, CANCHA...) y no su posicion (0, 1, 2...),
    // asi la base se entiende sola y no se rompe si cambia el orden del enum
    @Enumerated(EnumType.STRING)
    private TipoEspacio tipo;

    // Cuantas personas caben; el cupo de un evento no puede pasarse de aqui
    private Integer capacidad;

    // true = el lugar esta al aire libre (le afecta el clima)
    // false = el lugar es techado
    private Boolean esAlAireLibre;

    // Donde esta fisicamente (ejemplo: "Edificio B, planta alta")
    private String ubicacionFisica;

    // Si se puede usar ahorita o esta en reparacion.
    // Todo espacio nuevo nace DISPONIBLE
    @Enumerated(EnumType.STRING)
    private EstadoEspacio estado = EstadoEspacio.DISPONIBLE;

    // Borrado logico: 1 = activo, 0 = eliminado
    private Integer estatus = 1;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getFotoLugar() {
        return fotoLugar;
    }

    public void setFotoLugar(String fotoLugar) {
        this.fotoLugar = fotoLugar;
    }

    public TipoEspacio getTipo() {
        return tipo;
    }

    public void setTipo(TipoEspacio tipo) {
        this.tipo = tipo;
    }

    public Integer getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(Integer capacidad) {
        this.capacidad = capacidad;
    }

    public Boolean getEsAlAireLibre() {
        return esAlAireLibre;
    }

    public void setEsAlAireLibre(Boolean esAlAireLibre) {
        this.esAlAireLibre = esAlAireLibre;
    }

    public String getUbicacionFisica() {
        return ubicacionFisica;
    }

    public void setUbicacionFisica(String ubicacionFisica) {
        this.ubicacionFisica = ubicacionFisica;
    }

    public EstadoEspacio getEstado() {
        return estado;
    }

    public void setEstado(EstadoEspacio estado) {
        this.estado = estado;
    }

    public Integer getEstatus() {
        return estatus;
    }

    public void setEstatus(Integer estatus) {
        this.estatus = estatus;
    }

    // Para imprimir el espacio en la consola
    @Override
    public String toString() {
        return "Espacio [id=" + id + ", nombre=" + nombre + ", fotoLugar=" + fotoLugar
                + ", tipo=" + tipo + ", capacidad=" + capacidad
                + ", esAlAireLibre=" + esAlAireLibre + ", ubicacionFisica=" + ubicacionFisica
                + ", estado=" + estado + ", estatus=" + estatus + "]";
    }
}