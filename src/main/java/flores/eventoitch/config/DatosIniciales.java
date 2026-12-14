package flores.eventoitch.config;

import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.TipoUsuarioRepository;
import flores.eventoitch.service.ICodigoQRService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// se ejecuta una vez cada que arranca la aplicacion
@Component
public class DatosIniciales implements CommandLineRunner {

    @Autowired
    private TipoUsuarioRepository repoTipoUsuario;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private ICodigoQRService codigoQRService;

    @Override
    public void run(String... args) {
        // los 5 tipos de usuario; tambien son los roles de Spring Security
        crearTipo(TipoUsuario.ESTUDIANTE, "Alumno del instituto; se inscribe solo a los eventos");
        crearTipo(TipoUsuario.DOCENTE, "Maestro; consulta la asistencia de los alumnos y se inscribe con solicitud");
        crearTipo(TipoUsuario.ADMINISTRADOR, "Acceso a todo el sistema y cambia los roles");
        crearTipo(TipoUsuario.ORGANIZADOR, "Maneja sus eventos: agenda, inscripciones, asistencia, constancias y reportes");
        crearTipo(TipoUsuario.INVITADO, "Persona de otra institucion; se registra con su RFC y se inscribe con solicitud");

        // si todavia no hay ningun administrador se crea uno para poder entrar la primera vez
        if (usuarioService.buscarActivosPorTipo(TipoUsuario.ADMINISTRADOR).isEmpty()) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setApellidos("del sistema");
            admin.setNumeroControl("ADMIN001");
            admin.setEmail("admin@chilpancingo.tecnm.mx");
            admin.setTipoUsuario(repoTipoUsuario.findByNombre(TipoUsuario.ADMINISTRADOR));
            String error = usuarioService.guardarUsuario(admin, "admin123");
            if (error == null) {
                System.out.println("Se creo el administrador: usuario ADMIN001, contrasena admin123");
            } else {
                System.out.println("No se pudo crear el administrador: " + error);
            }
        }

        System.out.println("Los QR abren la direccion: " + codigoQRService.direccionBase());
    }

    private void crearTipo(String nombre, String descripcion) {
        if (repoTipoUsuario.findByNombre(nombre) == null) {
            TipoUsuario tipo = new TipoUsuario();
            tipo.setNombre(nombre);
            tipo.setDescripcion(descripcion);
            repoTipoUsuario.save(tipo);
        }
    }
}
