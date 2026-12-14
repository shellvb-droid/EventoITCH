package flores.eventoitch.Model;

import jakarta.persistence.*;

// Una categoria sirve para clasificar los eventos (Arte, Musica, Deportivo...).
// @Entity hace que esta clase se guarde como la tabla "categoria" en MySQL
@Entity
@Table(name = "categoria")
public class Categoria {

    // Llave primaria; MySQL la va generando sola (1, 2, 3...) con auto_increment
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Ejemplos: Academico, Deportivo, Cultural, Tecnologico
    private String nombre;

    private String descripcion;

    // Color en hexadecimal (por ejemplo #FF0000 = rojo).
    // Lo uso para reconocer a simple vista los eventos de cada categoria
    private String colorIdentificador;

    // Borrado logico: 1 = activa, 0 = eliminada.
    // Al "eliminar" no se borra el registro, solo cambia a 0 y deja de mostrarse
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getColorIdentificador() {
        return colorIdentificador;
    }

    public void setColorIdentificador(String colorIdentificador) {
        this.colorIdentificador = colorIdentificador;
    }

    public Integer getEstatus() {
        return estatus;
    }

    public void setEstatus(Integer estatus) {
        this.estatus = estatus;
    }

    // Para imprimir la categoria en la consola y revisar que se guardo bien
    @Override
    public String toString() {
        return "Categoria [id=" + id + ", nombre=" + nombre + ", descripcion=" + descripcion
                + ", colorIdentificador=" + colorIdentificador + ", estatus=" + estatus + "]";
    }
}