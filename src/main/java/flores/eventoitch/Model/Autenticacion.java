package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// credenciales de cada usuario para iniciar sesion. Tabla "autenticacion".
// Spring Security lee esta tabla (ver DatabaseWebSecurity) para revisar el username,
// la contrasena cifrada y el rol de quien quiere entrar
@Entity
@Table(name = "autenticacion")
public class Autenticacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Relacion One to One: cada usuario tiene una sola cuenta de acceso.
    // Columna "idUsuario", llave foranea hacia usuario(id)
    @OneToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    // Con lo que se inicia sesion: el numero de control o el RFC. No se puede repetir
    @Column(unique = true)
    private String username;

    // La contrasena nunca se guarda tal cual: se guarda cifrada con BCrypt
    // (por ejemplo $2a$10$Xk3...), por eso se llama "hash"
    private String passwordHash;

    // Relacion Many to One: muchas cuentas -> un tipo de usuario, que es su rol.
    // Columna "idRol", llave foranea hacia tipousuario(id).
    // Siempre es el mismo tipo que tiene el usuario; si el administrador cambia el tipo, cambia aqui tambien
    @ManyToOne
    @JoinColumn(name = "idRol")
    private TipoUsuario rol;

    // Fecha y hora de la ultima vez que el usuario entro al sistema
    private LocalDateTime ultimoAcceso;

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

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public TipoUsuario getRol() {
        return rol;
    }

    public void setRol(TipoUsuario rol) {
        this.rol = rol;
    }

    public LocalDateTime getUltimoAcceso() {
        return ultimoAcceso;
    }

    public void setUltimoAcceso(LocalDateTime ultimoAcceso) {
        this.ultimoAcceso = ultimoAcceso;
    }

    // No imprimo la contrasena cifrada
    @Override
    public String toString() {
        return "Autenticacion [id=" + id + ", usuario=" + (usuario != null ? usuario.getId() : null)
                + ", username=" + username + ", rol=" + (rol != null ? rol.getNombre() : null)
                + ", ultimoAcceso=" + ultimoAcceso + "]";
    }
}
