package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IClimaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Paginas que se ven sin iniciar sesion: el inicio (eventos presentes y futuros),
// el login y el registro de cuentas nuevas
@Controller
public class InicioController {

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private IClimaService climaService;

    // Ruta de la carpeta de imagenes definida en application.properties (las fotos de perfil tambien van ahi)
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // inicio (http://localhost:8080)
    // Todos, aun sin iniciar sesion, ven los eventos que estan pasando hoy y los que vienen.
    // No hay buscador
    @GetMapping("/")
    public String mostrarInicio(Authentication authentication, Model model) {
        List<Agenda> agendas = agendaService.buscarPresentesYFuturas();

        // Usuario que inicio sesion (null si nadie ha iniciado sesion)
        Usuario yo = null;
        if (authentication != null) {
            yo = usuarioService.buscarPorUsername(authentication.getName());
        }

        // Para cada evento (por su id): lugares libres, si tiene alerta de clima,
        // si todavia recibe inscripciones, el registro que yo tengo en el y si yo lo administro
        Map<Integer, Long> lugaresLibres = new HashMap<Integer, Long>();
        Map<Integer, Boolean> alertas = new HashMap<Integer, Boolean>();
        Map<Integer, Boolean> abiertos = new HashMap<Integer, Boolean>();
        Map<Integer, Inscripcion> misRegistros = new HashMap<Integer, Inscripcion>();
        Map<Integer, Boolean> administra = new HashMap<Integer, Boolean>();
        Map<Integer, String> dias = new HashMap<Integer, String>();
        for (Agenda agenda : agendas) {
            Evento evento = agenda.getEvento();
            long libres = evento.getCupoMaximo() - inscripcionService.contarInscritos(evento.getId());
            lugaresLibres.put(evento.getId(), libres < 0 ? 0 : libres);
            alertas.put(evento.getId(), climaService.tieneAlerta(evento.getId()));
            abiertos.put(evento.getId(), inscripcionService.aceptaInscripciones(evento));
            dias.put(evento.getId(), Utileria.describirHorario(agenda));
            if (yo != null) {
                misRegistros.put(evento.getId(), inscripcionService.buscarPorEventoYParticipante(evento.getId(), yo.getId()));
                administra.put(evento.getId(), eventoService.puedeAdministrar(evento, yo));
            }
        }
        model.addAttribute("agendas", agendas);
        model.addAttribute("lugaresLibres", lugaresLibres);
        model.addAttribute("alertas", alertas);
        model.addAttribute("abiertos", abiertos);
        model.addAttribute("misRegistros", misRegistros);
        model.addAttribute("administra", administra);
        model.addAttribute("dias", dias);
        // el estudiante se inscribe directo; docente, invitado y organizador mandan solicitud
        model.addAttribute("puedeInscribirse", yo != null && usuarioService.puedeInscribirse(yo));
        model.addAttribute("esEstudiante", yo != null && yo.esTipo(TipoUsuario.ESTUDIANTE));
        return "home";
    }

    // login
    // pagina de login propia; Spring Security procesa el POST a /login
    @GetMapping("/login")
    public String mostrarLogin() {
        return "login";
    }

    // registro
    // Se registran solos: los estudiantes (con su numero de control) y los invitados (con su RFC).
    // A docentes, organizadores y administradores los da de alta el administrador
    @GetMapping("/registro")
    public String mostrarFormRegistro(Model model) {
        model.addAttribute("usuario", new Usuario());
        model.addAttribute("tipo", TipoUsuario.ESTUDIANTE);
        return "formRegistro";
    }

    @PostMapping("/guardarregistro")
    public String guardarRegistro(Usuario usuario, Model model, RedirectAttributes attributes,
                                  @RequestParam("tipo") String tipo,
                                  @RequestParam("password") String password,
                                  @RequestParam(value = "archivoImagen", required = false) MultipartFile multiPart) {
        // Desde el registro solo se puede ser ESTUDIANTE o INVITADO (nadie se registra como administrador)
        if (!tipo.equals(TipoUsuario.ESTUDIANTE) && !tipo.equals(TipoUsuario.INVITADO)) {
            tipo = TipoUsuario.ESTUDIANTE;
        }
        usuario.setTipoUsuario(usuarioService.buscarTipoPorNombre(tipo));
        // el registro siempre es de una cuenta nueva (aunque alguien mande un id escondido)
        usuario.setId(null);

        // foto de perfil: se guarda en disco igual que las fotos de los espacios
        usuario.setFotografia(null);
        if (multiPart != null && !multiPart.isEmpty()) {
            usuario.setFotografia(Utileria.guardarArchivo(multiPart, rutaImagenes));
        }

        String error = usuarioService.guardarUsuario(usuario, password);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("tipo", tipo);
            return "formRegistro";
        }
        attributes.addFlashAttribute("msg", "Cuenta creada. Ya puedes iniciar sesión con tu "
                + (tipo.equals(TipoUsuario.INVITADO) ? "RFC" : "número de control") + " (" + usuario.getNumeroControl() + ")");
        return "redirect:/login";
    }
}
