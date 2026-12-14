package flores.eventoitch.Model;
import jakarta.persistence.*;

// los usuarios del sistema (estudiantes, docentes, invitados, organizadores y administradores).
// Sus datos para iniciar sesion (username y contrasena) estan en la tabla autenticacion.
// @Entity: le dice a JPA que esta clase representa una tabla de la base de datos
@Entity
// @Table: nombre que tendra la tabla en MySQL
@Table(name = "usuario")
public class Usuario {

    // @Id: este atributo es la llave primaria (primary key)
    @Id
    // identity: MySQL genera el id solo, con auto_increment (1, 2, 3...)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String nombre;
    private String apellidos;

    // Estudiantes y docentes: numero de control (8 caracteres).
    // Invitados (personas de fuera del tecnologico): RFC (13 caracteres).
    // Tambien es su username para iniciar sesion
    private String numeroControl;

    private String email;
    private String telefono;

    // Nombre del archivo de la foto. Si no se asigna ninguna, usa la imagen por defecto
    private String fotografia = "noImagen.jpg";

    // Relacion Many to One: muchos usuarios -> un tipo de usuario.
    // @JoinColumn crea en la tabla usuario la columna "idTipoUsuario",
    // que es llave foranea hacia tipousuario(id)
    @ManyToOne
    @JoinColumn(name = "idTipoUsuario")
    private TipoUsuario tipoUsuario;

    // Borrado logico: 1 = activo, 0 = inactivo. Todo registro nuevo nace activo
    private Integer estatus = 1;

    // metodo de apoyo
    // true si el usuario es del tipo indicado. En Thymeleaf: ${usuario.esTipo('ESTUDIANTE')}
    public boolean esTipo(String nombreTipo) {
        return tipoUsuario != null && tipoUsuario.getNombre().equals(nombreTipo);
    }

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

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getNumeroControl() {
        return numeroControl;
    }

    public void setNumeroControl(String numeroControl) {
        this.numeroControl = numeroControl;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getFotografia() {
        return fotografia;
    }

    public void setFotografia(String fotografia) {
        this.fotografia = fotografia;
    }

    public TipoUsuario getTipoUsuario() {
        return tipoUsuario;
    }

    public void setTipoUsuario(TipoUsuario tipoUsuario) {
        this.tipoUsuario = tipoUsuario;
    }

    public Integer getEstatus() {
        return estatus;
    }

    public void setEstatus(Integer estatus) {
        this.estatus = estatus;
    }

    // toString: sirve para imprimir el objeto en consola con System.out.println
    @Override
    public String toString() {
        return "Usuario [id=" + id + ", nombre=" + nombre + ", apellidos=" + apellidos
                + ", numeroControl=" + numeroControl + ", email=" + email
                + ", telefono=" + telefono + ", fotografia=" + fotografia
                + ", tipoUsuario=" + tipoUsuario + ", estatus=" + estatus + "]";
    }
}