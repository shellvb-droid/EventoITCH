package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.util.List;

// Antes era un enum; ahora es una tabla ("tipousuario") con 5 registros fijos:
// ESTUDIANTE, DOCENTE, administrador, organizador e INVITADO.
// Un usuario tiene un tipo y un tipo lo tienen muchos usuarios.
// El nombre del tipo tambien es el permiso (rol) que Spring Security revisa en cada pagina
@Entity
@Table(name = "tipousuario")
public class TipoUsuario {

    // Nombres de los 5 tipos. Se usan en el codigo para no escribir el texto a mano cada vez
    public static final String ESTUDIANTE = "ESTUDIANTE";
    public static final String DOCENTE = "DOCENTE";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String ORGANIZADOR = "ORGANIZADOR";
    public static final String INVITADO = "INVITADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // ESTUDIANTE, DOCENTE, administrador, organizador o INVITADO
    private String nombre;

    // Para que sirve el tipo (se muestra en el formulario de usuarios)
    private String descripcion;

    // Relacion One to Many (lado inverso): un tipo de usuario lo tienen muchos usuarios.
    // mappedBy indica que la llave foranea (idTipoUsuario) ya esta mapeada en el atributo "tipoUsuario" de Usuario
    @OneToMany(mappedBy = "tipoUsuario")
    private List<Usuario> usuarios;

    // Relacion One to Many (lado inverso): el tipo es el rol de muchas cuentas de autenticacion.
    // La llave foranea (idRol) esta en el atributo "rol" de Autenticacion
    @OneToMany(mappedBy = "rol")
    private List<Autenticacion> autenticaciones;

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

    public List<Usuario> getUsuarios() {
        return usuarios;
    }

    public void setUsuarios(List<Usuario> usuarios) {
        this.usuarios = usuarios;
    }

    public List<Autenticacion> getAutenticaciones() {
        return autenticaciones;
    }

    public void setAutenticaciones(List<Autenticacion> autenticaciones) {
        this.autenticaciones = autenticaciones;
    }

    // Solo el id y el nombre (si imprimiera la lista de usuarios, cada usuario volveria a imprimir su tipo)
    @Override
    public String toString() {
        return "TipoUsuario [id=" + id + ", nombre=" + nombre + "]";
    }
}
