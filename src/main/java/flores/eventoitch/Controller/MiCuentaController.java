package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IConstanciaService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// "Mi cuenta": lo que cada participante hace con sus cosas (estudiante, docente, invitado u organizador).
//  - Punto 6: inscribirse a un evento (el estudiante directo; los demas mandan solicitud)
//  - Punto 1: sus codigos QR (desde Mis inscripciones)
//  - Punto 3: ver y descargar sus constancias
//  - Punto 4: ver su historial de asistencias
// Todas sus rutas empiezan con /mi
@Controller
@RequestMapping("/mi")
public class MiCuentaController {

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IConstanciaService constanciaService;

    // inscribirme
    // Boton "Inscribirme" / "Solicitar inscripcion" de la pagina de inicio.
    // URL: /mi/inscribirme?idEvento=3
    @GetMapping("/inscribirme")
    public String inscribirme(@RequestParam("idEvento") Integer idEvento, Authentication authentication,
                              RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        String error;
        if (yo.esTipo(TipoUsuario.ESTUDIANTE)) {
            // El estudiante se inscribe solito con ayuda del sistema
            error = inscripcionService.inscribir(idEvento, yo.getId());
        } else {
            // Docente, invitado u organizador: manda una solicitud al organizador del evento
            error = inscripcionService.solicitar(idEvento, yo.getId());
        }
        if (error != null) {
            attributes.addFlashAttribute("error", error);
            return "redirect:/";
        }
        Inscripcion inscripcion = inscripcionService.buscarPorEventoYParticipante(idEvento, yo.getId());
        if (inscripcion.getEstado() == EstadoInscripcion.INSCRITO) {
            attributes.addFlashAttribute("msg", "Listo, quedaste INSCRITO en " + inscripcion.getEvento().getTitulo()
                    + ". Tus códigos QR están en Mis inscripciones.");
        } else if (inscripcion.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA) {
            attributes.addFlashAttribute("msg", "El cupo está lleno: quedaste en la lista de espera, posición "
                    + inscripcionService.posicionEnListaEspera(inscripcion));
        } else {
            attributes.addFlashAttribute("msg", "Tu solicitud para " + inscripcion.getEvento().getTitulo()
                    + " se envió al organizador. Te llegará una notificación cuando la revise.");
        }
        return "redirect:/mi/inscripciones";
    }

    // mis inscripciones (y sus qr)
    @GetMapping("/inscripciones")
    public String misInscripciones(Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Inscripcion> inscripciones = inscripcionService.buscarPorParticipante(yo.getId());
        // id de la inscripcion -> posicion en la lista de espera / horario del evento / si se puede dar de baja
        Map<Integer, Integer> posiciones = new HashMap<Integer, Integer>();
        Map<Integer, Agenda> agendas = new HashMap<Integer, Agenda>();
        Map<Integer, Boolean> bajas = new HashMap<Integer, Boolean>();
        for (Inscripcion inscripcion : inscripciones) {
            posiciones.put(inscripcion.getId(), inscripcionService.posicionEnListaEspera(inscripcion));
            agendas.put(inscripcion.getId(), agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId()));
            bajas.put(inscripcion.getId(), inscripcionService.sePuedeDarDeBaja(inscripcion));
        }
        model.addAttribute("inscripciones", inscripciones);
        model.addAttribute("posiciones", posiciones);
        model.addAttribute("agendas", agendas);
        model.addAttribute("bajas", bajas);
        return "mi/misInscripciones";
    }

    // Darme de baja (o cancelar mi solicitud). Solo de mis inscripciones
    @GetMapping("/cancelar")
    public String cancelar(@RequestParam("id") Integer id, Authentication authentication,
                           RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Inscripcion inscripcion = inscripcionService.buscarPorId(id);
        if (inscripcion == null || !inscripcion.getEstudiante().getId().equals(yo.getId())) {
            throw new AccessDeniedException("Solo puedes darte de baja de tus propias inscripciones");
        }
        String error = inscripcionService.cancelar(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Listo, se canceló tu registro en " + inscripcion.getEvento().getTitulo());
        }
        return "redirect:/mi/inscripciones";
    }

    // mis constancias
    @GetMapping("/constancias")
    public String misConstancias(Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        revisarQueParticipe(yo);
        model.addAttribute("constancias", constanciaService.buscarPorParticipante(yo.getId()));
        return "mi/misConstancias";
    }

    // mis asistencias
    // Es el mismo historial que el docente ve de un estudiante; ahi se revisa que cada quien vea solo el suyo
    @GetMapping("/asistencias")
    public String misAsistencias(Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        return "redirect:/asistencia/historial/" + yo.getId();
    }

    // El docente (y el organizador que se cambio de rol) solo tiene QR y constancias
    // si participa en algun evento. Si no, ve la pagina "No tienes acceso".
    // El administrador si puede abrirlas (si no participa, solo ve la lista vacia)
    private void revisarQueParticipe(Usuario yo) {
        boolean siempre = yo.esTipo(TipoUsuario.ESTUDIANTE) || yo.esTipo(TipoUsuario.INVITADO)
                || yo.esTipo(TipoUsuario.ADMINISTRADOR);
        if (!siempre && !inscripcionService.participaEnEventos(yo.getId())) {
            throw new AccessDeniedException("Solo los que participan en un evento tienen constancias");
        }
    }
}
