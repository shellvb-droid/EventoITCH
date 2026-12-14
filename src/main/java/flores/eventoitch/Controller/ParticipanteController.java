package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IConstanciaService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import flores.eventoitch.util.Pagina;
import jakarta.servlet.http.HttpServletRequest;

// Como todavia no hay inicio de sesion, cada participante tiene su "panel":
// una pagina con sus inscripciones, sus QR, sus constancias y sus avisos.
// Todas sus rutas empiezan con /participante
@Controller
@RequestMapping("/participante")
public class ParticipanteController {

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IConstanciaService constanciaService;

    @Autowired
    private INotificacionService notificacionService;

    // listar
    @GetMapping("/listarparticipante")
    public String listar(@RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Model model) {
        mandarPagina(usuarioService.buscarParticipantes(), pagina, request, model);
        return "participante/listarParticipante";
    }

    // URL: /participante/buscarpornombre?nombre=ana  (busca en nombre, apellidos y numero de control)
    @GetMapping("/buscarpornombre")
    public String buscarPorNombre(@RequestParam("nombre") String nombre,
                                  @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                                  Model model) {
        mandarPagina(usuarioService.buscarParticipantes(nombre), pagina, request, model);
        model.addAttribute("busqueda", "nombre, apellidos o numero de control contiene \"" + nombre + "\"");
        return "participante/listarParticipante";
    }

    // panel
    @GetMapping("/panelparticipante/{id}")
    public String verPanel(@PathVariable("id") Integer id, Model model) {
        Usuario usuario = usuarioService.buscarUsuarioPorId(id);
        if (usuario == null) {
            return "redirect:/participante/listarparticipante";
        }
        List<Inscripcion> inscripciones = inscripcionService.buscarPorParticipante(id);

        // id de la inscripcion -> posicion en la lista de espera / horario del evento
        Map<Integer, Integer> posiciones = new HashMap<Integer, Integer>();
        Map<Integer, Agenda> agendas = new HashMap<Integer, Agenda>();
        Map<Integer, Boolean> bajas = new HashMap<Integer, Boolean>();
        for (Inscripcion inscripcion : inscripciones) {
            posiciones.put(inscripcion.getId(), inscripcionService.posicionEnListaEspera(inscripcion));
            agendas.put(inscripcion.getId(), agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId()));
            // si todavia se puede dar de baja (inscrito o en espera, y el evento no ha empezado)
            bajas.put(inscripcion.getId(), inscripcionService.sePuedeDarDeBaja(inscripcion));
        }

        model.addAttribute("usuario", usuario);
        model.addAttribute("inscripciones", inscripciones);
        model.addAttribute("posiciones", posiciones);
        model.addAttribute("agendas", agendas);
        model.addAttribute("bajas", bajas);
        model.addAttribute("constancias", constanciaService.buscarPorParticipante(id));
        model.addAttribute("notificaciones", notificacionService.buscarPorUsuario(id));
        model.addAttribute("sinLeerUsuario", notificacionService.contarSinLeer(id));
        return "participante/panelParticipante";
    }

    // id del usuario -> cuantos avisos tiene sin leer
    // Manda a la vista solo los 25 participantes de la pagina; los avisos sin leer se cuentan solo para ellos
    private void mandarPagina(List<Usuario> lista, int pagina, HttpServletRequest request, Model model) {
        Pagina<Usuario> paginaActual = Pagina.de(lista, pagina, request);
        model.addAttribute("listaParticipante", paginaActual.getElementos());
        model.addAttribute("pagina", paginaActual);
        model.addAttribute("sinLeer", contarSinLeer(paginaActual.getElementos()));
    }

    private Map<Integer, Long> contarSinLeer(List<Usuario> lista) {
        Map<Integer, Long> sinLeer = new HashMap<Integer, Long>();
        for (Usuario usuario : lista) {
            sinLeer.put(usuario.getId(), notificacionService.contarSinLeer(usuario.getId()));
        }
        return sinLeer;
    }
}
