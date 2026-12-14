package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Clima;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IClimaService;
import flores.eventoitch.service.IEventoService;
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
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

// Clima. Las alertas las ven todos los que iniciaron sesion;
// consultar el clima y decidir que hacer con un evento en riesgo es del organizador del evento y del administrador.
// Todas sus rutas empiezan con /clima
@Controller
@RequestMapping("/clima")
public class ClimaController {

    @Autowired
    private IClimaService climaService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    // Eventos al aire libre que todavia no pasan, con el pronostico de cada uno de sus dias
    @GetMapping("/listarclima")
    public String listar(Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Agenda> alAireLibre = new LinkedList<Agenda>();
        // id del evento -> su pronostico / si tiene alerta / si yo lo administro (para los botones)
        Map<Integer, List<Clima>> pronosticos = new HashMap<Integer, List<Clima>>();
        Map<Integer, Boolean> alertas = new HashMap<Integer, Boolean>();
        Map<Integer, Boolean> administra = new HashMap<Integer, Boolean>();
        for (Agenda agenda : agendaService.buscarPresentesYFuturas()) {
            Evento evento = agenda.getEvento();
            if (!Boolean.TRUE.equals(evento.getEsAlAireLibre())) {
                continue;
            }
            alAireLibre.add(agenda);
            pronosticos.put(evento.getId(), climaService.buscarPorEvento(evento.getId()));
            alertas.put(evento.getId(), climaService.tieneAlerta(evento.getId()));
            administra.put(evento.getId(), eventoService.puedeAdministrar(evento, yo));
        }
        model.addAttribute("agendas", alAireLibre);
        model.addAttribute("pronosticos", pronosticos);
        model.addAttribute("alertas", alertas);
        model.addAttribute("administra", administra);
        return "clima/listarClima";
    }

    // consultar
    // Boton "Consultar clima": le pregunta al microservicio en ese momento
    @GetMapping("/consultar")
    public String consultar(@RequestParam("idEvento") Integer idEvento, Authentication authentication,
                            RedirectAttributes attributes) {
        revisarPermiso(idEvento, authentication);
        String error = climaService.consultarEvento(idEvento);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else if (climaService.tieneAlerta(idEvento)) {
            attributes.addFlashAttribute("error", "Evento en riesgo por condiciones meteorológicas. Elige qué hacer con el evento.");
        } else {
            attributes.addFlashAttribute("msg", "Clima consultado: no hay riesgo para el evento");
        }
        return "redirect:/clima/listarclima";
    }

    // decision del organizador
    // El sistema no cancela solo: el organizador elige que hacer con el evento en riesgo.
    //  - mantener: el evento sigue igual (estado MANTENIDO)
    //  - cancelar: se cancela y se avisa a los inscritos
    //  - ubicacion o reprogramar: se abre la agenda para cambiar el lugar o la fecha
    //    (al guardar la agenda, el evento pasa a CAMBIO_UBICACION o REPROGRAMADO y se avisa a los inscritos)
    @GetMapping("/decision")
    public String decidir(@RequestParam("idEvento") Integer idEvento, @RequestParam("opcion") String opcion,
                          Authentication authentication, RedirectAttributes attributes) {
        Evento evento = revisarPermiso(idEvento, authentication);
        EstadoEvento estadoAnterior = evento.getEstado();

        if (opcion.equals("MANTENER")) {
            evento.setEstado(EstadoEvento.MANTENIDO);
            eventoService.actualizar(evento);
            attributes.addFlashAttribute("msg", "El evento " + evento.getTitulo() + " se mantiene (MANTENIDO)");
            return "redirect:/clima/listarclima";
        }
        if (opcion.equals("CANCELAR")) {
            evento.setEstado(EstadoEvento.CANCELADO);
            // guardarEvento libera el espacio en la agenda; despues se cancelan las inscripciones y se avisa
            String error = eventoService.guardarEvento(evento);
            if (error != null) {
                attributes.addFlashAttribute("error", error);
                return "redirect:/clima/listarclima";
            }
            inscripcionService.actualizarPorCambioDeEvento(evento, estadoAnterior, evento.getCupoMaximo());
            attributes.addFlashAttribute("msg", "El evento " + evento.getTitulo() + " se canceló y se avisó a los inscritos");
            return "redirect:/clima/listarclima";
        }
        // Cambiar ubicacion o reprogramar: se edita el horario en la agenda
        Agenda agenda = agendaService.buscarAgendaDeEvento(idEvento);
        if (agenda == null) {
            attributes.addFlashAttribute("error", "El evento no tiene horario en la agenda");
            return "redirect:/clima/listarclima";
        }
        attributes.addFlashAttribute("msg", opcion.equals("UBICACION")
                ? "Elige el nuevo lugar del evento y guarda"
                : "Cambia la fecha o el horario del evento y guarda");
        return "redirect:/agenda/editaragenda/" + agenda.getId() + "?volver=clima";
    }

    // Solo el organizador del evento y el administrador; si no, "No tienes acceso"
    private Evento revisarPermiso(Integer idEvento, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (!eventoService.puedeAdministrar(evento, yo)) {
            throw new AccessDeniedException("Solo el organizador del evento o el administrador");
        }
        return evento;
    }
}
