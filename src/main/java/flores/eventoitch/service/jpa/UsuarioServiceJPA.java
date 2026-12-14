package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Autenticacion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.AutenticacionRepository;
import flores.eventoitch.repositorio.TipoUsuarioRepository;
import flores.eventoitch.repositorio.UsuarioRepository;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioServiceJPA implements IUsuarioService {

    // Los tipos de usuario que aparecen en la lista de Participantes.
    // List.of arma una lista que ya no se puede modificar
    private static final List<String> TIPOS_PARTICIPANTE =
            List.of(TipoUsuario.ESTUDIANTE, TipoUsuario.DOCENTE, TipoUsuario.INVITADO);

    @Autowired
    private UsuarioRepository repoUsuario;

    @Autowired
    private TipoUsuarioRepository repoTipoUsuario;

    @Autowired
    private AutenticacionRepository repoAutenticacion;

    // cifra las contrasenas con BCrypt (bean definido en DatabaseWebSecurity)
    @Autowired
    private PasswordEncoder passwordEncoder;

    // consultas

    @Override
    public List<Usuario> buscarTodos() {
        return repoUsuario.findAll(Sort.by(Sort.Direction.ASC, "nombre", "apellidos"));
    }

    @Override
    public List<Usuario> buscarUsuarios(String texto) {
        String buscado = texto.trim();
        return repoUsuario
                .findByNombreContainingOrApellidosContainingOrNumeroControlContainingOrderByNombreAsc(buscado, buscado, buscado);
    }

    @Override
    public List<Usuario> buscarOrganizadores() {
        // Solo usuarios organizador que esten activos (para el formulario de eventos)
        return repoUsuario.findByTipoUsuarioNombreAndEstatus(TipoUsuario.ORGANIZADOR, 1);
    }

    @Override
    public List<Usuario> buscarActivosPorTipo(String nombreTipo) {
        return repoUsuario.findByTipoUsuarioNombreAndEstatus(nombreTipo, 1);
    }

    @Override
    public List<Usuario> buscarParticipantes() {
        return repoUsuario.findByTipoUsuarioNombreInAndEstatusOrderByNombreAsc(TIPOS_PARTICIPANTE, 1);
    }

    @Override
    public List<Usuario> buscarParticipantes(String texto) {
        // De lo que encontro la consulta, solo se quedan los participantes activos
        // (estudiantes, docentes e invitados; el organizador, el administrador y los inactivos no)
        List<Usuario> participantes = new LinkedList<Usuario>();
        for (Usuario usuario : buscarUsuarios(texto)) {
            if (usuario.getEstatus() == 1 && TIPOS_PARTICIPANTE.contains(usuario.getTipoUsuario().getNombre())) {
                participantes.add(usuario);
            }
        }
        return participantes;
    }

    @Override
    public List<Usuario> buscarEstudiantes(String texto) {
        List<Usuario> estudiantes = new LinkedList<Usuario>();
        for (Usuario usuario : buscarUsuarios(texto)) {
            if (usuario.getEstatus() == 1 && usuario.esTipo(TipoUsuario.ESTUDIANTE)) {
                estudiantes.add(usuario);
            }
        }
        return estudiantes;
    }

    @Override
    public Usuario buscarUsuarioPorId(Integer id) {
        Optional<Usuario> optional = repoUsuario.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public Usuario buscarPorUsername(String username) {
        Autenticacion autenticacion = repoAutenticacion.findByUsername(username);
        if (autenticacion == null) {
            return null;
        }
        return autenticacion.getUsuario();
    }

    @Override
    public Autenticacion buscarAutenticacion(Integer idUsuario) {
        return repoAutenticacion.findByUsuarioId(idUsuario);
    }

    @Override
    public List<TipoUsuario> buscarTiposUsuario() {
        return repoTipoUsuario.findAll();
    }

    @Override
    public TipoUsuario buscarTipoPorNombre(String nombre) {
        return repoTipoUsuario.findByNombre(nombre);
    }

    @Override
    public boolean puedeInscribirse(Usuario usuario) {
        return usuario != null && usuario.getEstatus() == 1
                && (TIPOS_PARTICIPANTE.contains(usuario.getTipoUsuario().getNombre())
                    || usuario.esTipo(TipoUsuario.ORGANIZADOR));
    }

    // guardar
    // Las reglas se revisan en orden; en cuanto una falla, regreso su mensaje

    @Override
    public String guardarUsuario(Usuario usuario, String password) {

        // 1) Nombre y apellidos obligatorios (trim() quita espacios del inicio y del final)
        if (usuario.getNombre() == null || usuario.getNombre().isBlank()
                || usuario.getApellidos() == null || usuario.getApellidos().isBlank()) {
            return "El nombre y los apellidos son obligatorios";
        }

        // 2) Del formulario solo llega el id del tipo: traemos el tipo completo
        TipoUsuario tipo = null;
        if (usuario.getTipoUsuario() != null && usuario.getTipoUsuario().getId() != null) {
            tipo = repoTipoUsuario.findById(usuario.getTipoUsuario().getId()).orElse(null);
        }
        if (tipo == null) {
            return "Selecciona el tipo de usuario";
        }

        // 3) Numero de control o RFC: sin espacios y en mayusculas (toUpperCase)
        String numero = usuario.getNumeroControl() == null ? "" : usuario.getNumeroControl().trim().toUpperCase();
        String errorNumero = revisarNumeroControl(numero, tipo.getNombre());
        if (errorNumero != null) {
            return errorNumero;
        }

        // 4) El numero de control no se puede repetir (tambien es el username).
        //    Si ya existia pero estaba dado de baja, se reactiva con los datos nuevos
        Usuario otro = repoUsuario.findByNumeroControl(numero);
        boolean reactivar = false;
        if (otro != null && !otro.getId().equals(usuario.getId())) {
            if (usuario.getId() == null && otro.getEstatus() == 0) {
                reactivar = true;
                usuario.setId(otro.getId());
            } else {
                return "Ya existe un usuario con el numero de control / RFC " + numero;
            }
        }

        // 5) Usuario nuevo (o reactivado): la contrasena es obligatoria
        boolean esNuevo = usuario.getId() == null || reactivar;
        boolean cambiaPassword = password != null && !password.isBlank();
        if (esNuevo && !cambiaPassword) {
            return "La contraseña es obligatoria";
        }
        if (cambiaPassword && password.length() < 6) {
            return "La contraseña debe tener al menos 6 caracteres";
        }

        // 6) Al editar se carga el usuario de la BD y solo se cambian los datos del formulario,
        //    asi no se pierde su estatus
        Usuario guardar = usuario;
        if (usuario.getId() != null) {
            guardar = buscarUsuarioPorId(usuario.getId());
            guardar.setNombre(usuario.getNombre());
            guardar.setApellidos(usuario.getApellidos());
            guardar.setEmail(usuario.getEmail());
            guardar.setTelefono(usuario.getTelefono());
            if (usuario.getFotografia() != null) {
                guardar.setFotografia(usuario.getFotografia());
            }
        }
        guardar.setNombre(guardar.getNombre().trim());
        guardar.setApellidos(guardar.getApellidos().trim());
        guardar.setNumeroControl(numero);
        guardar.setTipoUsuario(tipo);
        // sin foto se usa la imagen por defecto (igual que en espacios)
        if (guardar.getFotografia() == null) {
            guardar.setFotografia("noImagen.jpg");
        }
        if (esNuevo) {
            guardar.setEstatus(1);
        }
        repoUsuario.save(guardar);   // sin id -> INSERT | con id -> UPDATE

        // 7) Su cuenta de acceso: username = numero de control, rol = su tipo,
        //    y la contrasena cifrada con BCrypt (solo si se escribio una)
        Autenticacion autenticacion = repoAutenticacion.findByUsuarioId(guardar.getId());
        if (autenticacion == null) {
            autenticacion = new Autenticacion();
            autenticacion.setUsuario(guardar);
        }
        autenticacion.setUsername(numero);
        autenticacion.setRol(tipo);
        if (cambiaPassword) {
            autenticacion.setPasswordHash(passwordEncoder.encode(password));
        }
        repoAutenticacion.save(autenticacion);

        // Para que el controlador sepa el id del usuario guardado
        usuario.setId(guardar.getId());
        System.out.println("Usuario guardado: " + guardar + (reactivar ? " (reactivado)" : ""));
        return null;
    }

    // Estudiantes y docentes: numero de control de 8 letras o numeros.
    // Invitados: RFC de 13 caracteres (4 letras, 6 numeros de la fecha de nacimiento y 3 de homoclave).
    // Organizadores y administradores: cualquiera de los dos.
    // matches() revisa si el texto cumple el patron: [A-Z0-9]{8} = exactamente 8 letras mayusculas o numeros
    private String revisarNumeroControl(String numero, String tipo) {
        boolean esNumeroControl = numero.matches("[A-Z0-9]{8}");
        boolean esRfc = numero.matches("[A-ZÑ&]{4}[0-9]{6}[A-Z0-9]{3}");
        if (tipo.equals(TipoUsuario.ESTUDIANTE) || tipo.equals(TipoUsuario.DOCENTE)) {
            if (!esNumeroControl) {
                return "El numero de control debe tener 8 letras o numeros (por ejemplo 23520101)";
            }
        } else if (tipo.equals(TipoUsuario.INVITADO)) {
            if (!esRfc) {
                return "El RFC debe tener 13 caracteres: 4 letras, 6 numeros y 3 letras o numeros (por ejemplo PEMA900215AB1)";
            }
        } else if (!esNumeroControl && !esRfc) {
            return "Escribe un numero de control (8 caracteres) o un RFC (13 caracteres)";
        }
        return null;
    }

    @Override
    public void eliminarUsuario(Integer id) {
        Usuario usuario = buscarUsuarioPorId(id);
        if (usuario != null) {
            usuario.setEstatus(0);
            repoUsuario.save(usuario);
        }
    }

    @Override
    public void activarUsuario(Integer id) {
        Usuario usuario = buscarUsuarioPorId(id);
        if (usuario != null) {
            usuario.setEstatus(1);
            repoUsuario.save(usuario);
        }
    }

    @Override
    public void cambiarTipo(Usuario usuario, String nombreTipo) {
        TipoUsuario tipo = repoTipoUsuario.findByNombre(nombreTipo);
        usuario.setTipoUsuario(tipo);
        repoUsuario.save(usuario);
        // el rol de su cuenta siempre es el mismo que su tipo
        Autenticacion autenticacion = repoAutenticacion.findByUsuarioId(usuario.getId());
        if (autenticacion != null) {
            autenticacion.setRol(tipo);
            repoAutenticacion.save(autenticacion);
        }
    }

    @Override
    public void registrarAcceso(Usuario usuario) {
        Autenticacion autenticacion = repoAutenticacion.findByUsuarioId(usuario.getId());
        if (autenticacion == null) {
            return;
        }
        // Para no guardar en cada clic, solo se actualiza si paso mas de un minuto desde la ultima vez
        LocalDateTime ahora = LocalDateTime.now();
        if (autenticacion.getUltimoAcceso() == null || autenticacion.getUltimoAcceso().plusMinutes(1).isBefore(ahora)) {
            autenticacion.setUltimoAcceso(ahora);
            repoAutenticacion.save(autenticacion);
        }
    }

    @Override
    public void cambiarPassword(Usuario usuario, String password) {
        Autenticacion autenticacion = repoAutenticacion.findByUsuarioId(usuario.getId());
        if (autenticacion != null) {
            autenticacion.setPasswordHash(passwordEncoder.encode(password));
            repoAutenticacion.save(autenticacion);
        }
    }
}
