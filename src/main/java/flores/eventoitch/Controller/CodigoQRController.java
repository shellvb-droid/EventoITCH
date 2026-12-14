package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.ICodigoQRService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;

// Controlador de los codigos QR. Todas sus rutas empiezan con /qr
@Controller
@RequestMapping("/qr")
public class CodigoQRController {

    @Autowired
    private ICodigoQRService codigoQRService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IUsuarioService usuarioService;

    // Muestra los QR personales de una inscripcion, uno por cada dia del evento.
    // Los que todavia no existen se generan al abrir esta pagina.
    // Los ve el dueno de la inscripcion, el organizador del evento y el administrador
    // URL: /qr/codigosinscripcion/5
    @GetMapping("/codigosinscripcion/{idInscripcion}")
    public String verCodigos(@PathVariable("idInscripcion") Integer idInscripcion, Authentication authentication,
                             Model model) {
        Inscripcion inscripcion = inscripcionService.buscarPorId(idInscripcion);
        if (inscripcion == null) {
            return "redirect:/";
        }
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        boolean esMia = inscripcion.getEstudiante().getId().equals(yo.getId());
        if (!esMia && !eventoService.puedeAdministrar(inscripcion.getEvento(), yo)) {
            throw new AccessDeniedException("Esos codigos QR no son tuyos");
        }
        model.addAttribute("inscripcion", inscripcion);
        model.addAttribute("agenda", agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId()));
        model.addAttribute("codigos", codigoQRService.obtenerCodigosDeInscripcion(inscripcion));
        model.addAttribute("esMia", esMia);
        // Para marcar en la pagina cual es el QR de hoy
        model.addAttribute("hoy", LocalDate.now());
        return "qr/codigosQR";
    }

    // QR del evento del dia de hoy, para proyectarlo en la entrada.
    // Cada participante lo escanea con su celular y se registra su asistencia.
    // Solo el organizador del evento y el administrador
    // URL: /qr/evento/3
    @GetMapping("/evento/{idEvento}")
    public String verQRDelEvento(@PathVariable("idEvento") Integer idEvento, Authentication authentication,
                                 Model model) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (!eventoService.puedeAdministrar(evento, yo)) {
            throw new AccessDeniedException("Este evento no es tuyo");
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(idEvento);
        LocalDate hoy = LocalDate.now();
        model.addAttribute("evento", evento);
        model.addAttribute("agenda", agenda);
        model.addAttribute("hoy", hoy);
        // Solo hay QR si hoy es un dia del evento
        boolean hoyHayEvento = agenda != null && agenda.esDiaDelEvento(hoy);
        model.addAttribute("hoyHayEvento", hoyHayEvento);
        if (hoyHayEvento) {
            model.addAttribute("imagenQR", codigoQRService.imagenQRDelEvento(idEvento, hoy));
            model.addAttribute("codigo", codigoQRService.codigoDelEvento(idEvento, hoy));
        }
        return "qr/qrEvento";
    }
}
