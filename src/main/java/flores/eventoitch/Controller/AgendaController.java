package flores.eventoitch.Controller;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Espacio;
import flores.eventoitch.Model.EstadoDisponibilidad;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IEspacioService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedList;
import java.util.List;

// Controlador de la Agenda: los horarios de cada evento.
// Todas sus rutas empiezan con /agenda
@Controller
@RequestMapping("/agenda")
public class AgendaController {

    @Autowired
    private IAgendaService agendaService;

    // Para llenar el <select> de eventos del formulario
    @Autowired
    private IEventoService eventoService;

    // Para avisar a los inscritos si cambia la fecha o la hora del evento
    @Autowired
    private IInscripcionService inscripcionService;

    // Para el <select> de espacios (el lugar se puede cambiar si el del evento ya esta ocupado)
    @Autowired
    private IEspacioService espacioService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    @GetMapping("/listaragenda")
    public String listar(Authentication authentication, Model model) {
        // el organizador solo ve los horarios de sus eventos
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarTodasAgendas(), authentication));
        return "agenda/listarAgenda";
    }

    // crear
    // URL: /agenda/crearagenda
    //  - desde Agenda: se elige el evento (solo los que todavia no tienen horario)
    //  - ?idEvento=3 (boton del detalle del evento): el evento queda fijo y al guardar se regresa al evento
    @GetMapping("/crearagenda")
    public String mostrarFormularioCrear(@RequestParam(value = "idEvento", required = false) Integer idEvento,
                                         Authentication authentication, Model model) {
        Agenda agenda = new Agenda();
        // objetos vacios para que th:field pueda llenar evento.id y espacio.id
        Evento evento = new Evento();
        evento.setId(idEvento);
        agenda.setEvento(evento);
        agenda.setEspacio(new Espacio());
        model.addAttribute("agenda", agenda);
        if (idEvento != null) {
            Evento eventoFijo = eventoService.buscarEventoPorId(idEvento);
            revisarPermiso(eventoFijo, authentication);
            model.addAttribute("eventoFijo", eventoFijo);
            model.addAttribute("volver", "evento");
            // se trae el lugar del evento; se puede cambiar por si ya esta ocupado
            agenda.setEspacio(eventoFijo.getEspacio());
        }
        agregarCatalogos(model, authentication);
        return "agenda/formAgenda";
    }

    // Recibe el formulario de crear y de editar (es el mismo formulario)
    // id vacio -> INSERT | id con valor (campo oculto) -> UPDATE
    // "volver" (campo oculto) = "evento" cuando se llego desde el detalle del evento
    @PostMapping("/guardaragenda")
    public String guardar(Agenda agenda, BindingResult result, Model model, Authentication authentication,
                          @RequestParam(value = "volver", required = false) String volver,
                          RedirectAttributes attributes) {
        if (result.hasErrors()) {
            for (ObjectError error : result.getAllErrors()) {
                System.out.println("Ocurrio un error: " + error.getDefaultMessage());
            }
            agregarCatalogosConEventoFijo(model, agenda, volver, authentication);
            return "agenda/formAgenda";
        }

        // El organizador solo agenda sus eventos
        Evento evento = null;
        if (agenda.getEvento() != null && agenda.getEvento().getId() != null) {
            evento = eventoService.buscarEventoPorId(agenda.getEvento().getId());
        }
        if (evento != null) {
            revisarPermiso(evento, authentication);
        }

        // Al editar guardo las fechas, horas y el lugar de antes, para saber si cambiaron.
        // (se copian a variables porque al guardar, el objeto que viene de la BD se actualiza)
        String horarioAnterior = null;
        Boolean finDeSemanaAnterior = false;
        if (agenda.getId() != null) {
            Agenda original = agendaService.buscarAgendaPorId(agenda.getId());
            if (original != null) {
                horarioAnterior = original.getFechaInicio() + " " + original.getFechaFin() + " "
                        + original.getHoraInicio() + " " + original.getHoraFin();
                finDeSemanaAnterior = original.getPermitirFinDeSemana();
            }
        }
        Integer espacioAnterior = evento != null && evento.getEspacio() != null ? evento.getEspacio().getId() : null;
        EstadoEvento estadoAnterior = evento != null ? evento.getEstado() : null;

        // Solo el administrador puede habilitar sabados y domingos.
        // Si es el organizador, se deja como estaba (aunque alguien mande la casilla marcada)
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (!yo.esTipo(TipoUsuario.ADMINISTRADOR)) {
            agenda.setPermitirFinDeSemana(finDeSemanaAnterior);
        }

        // El servicio valida evento, espacio, fechas, horas y traslape
        String error = agendaService.guardarAgenda(agenda);
        if (error != null) {
            model.addAttribute("error", error);
            agregarCatalogosConEventoFijo(model, agenda, volver, authentication);
            return "agenda/formAgenda";
        }

        String horarioNuevo = agenda.getFechaInicio() + " " + agenda.getFechaFin() + " "
                + agenda.getHoraInicio() + " " + agenda.getHoraFin();
        boolean cambioHorario = horarioAnterior != null && !horarioAnterior.equals(horarioNuevo);
        boolean cambioLugar = espacioAnterior != null && !espacioAnterior.equals(agenda.getEspacio().getId());

        if (estadoAnterior == EstadoEvento.EN_RIESGO && (cambioLugar || cambioHorario)) {
            // Evento en riesgo por el clima: el organizador decidio cambiarlo de lugar o reprogramarlo.
            // El evento cambia de estado y actualizarPorCambioDeEvento avisa a los inscritos
            Evento cambiado = agenda.getEvento();
            cambiado.setEstado(cambioLugar ? EstadoEvento.CAMBIO_UBICACION : EstadoEvento.REPROGRAMADO);
            eventoService.actualizar(cambiado);
            inscripcionService.actualizarPorCambioDeEvento(cambiado, estadoAnterior, cambiado.getCupoMaximo());
        } else {
            // Si cambio la fecha o la hora, o el lugar, se avisa a los inscritos y a la lista de espera
            if (cambioHorario) {
                inscripcionService.avisarCambioDeHorario(agenda.getEvento(), agenda);
            }
            if (cambioLugar) {
                inscripcionService.avisarCambioDeLugar(agenda.getEvento());
            }
        }

        System.out.println("Agenda guardada: " + agenda);
        attributes.addFlashAttribute("msg", "Horario guardado correctamente");
        // Se regresa a la pagina de donde se vino
        if ("evento".equals(volver)) {
            return "redirect:/evento/detalleevento/" + agenda.getEvento().getId();
        }
        if ("clima".equals(volver)) {
            return "redirect:/clima/listarclima";
        }
        return "redirect:/agenda/listaragenda";
    }

    // editar
    // Al editar, el evento no se cambia (el horario es de ese evento): se muestra fijo.
    // Opcional: ?volver=evento cuando se llega desde el detalle del evento
    @GetMapping("/editaragenda/{id}")
    public String mostrarFormularioEditar(@PathVariable("id") Integer id,
                                          @RequestParam(value = "volver", required = false) String volver,
                                          Authentication authentication, Model model) {
        Agenda agenda = agendaService.buscarAgendaPorId(id);
        if (agenda == null) {
            return "redirect:/agenda/listaragenda";
        }
        revisarPermiso(agenda.getEvento(), authentication);
        model.addAttribute("agenda", agenda);
        model.addAttribute("eventoFijo", agenda.getEvento());
        model.addAttribute("volver", volver);
        agregarCatalogos(model, authentication);
        // se reutiliza el mismo formulario de alta, ya con los datos cargados
        return "agenda/formAgenda";
    }

    // detalle
    @GetMapping("/detalleagenda/{id}")
    public String verDetalle(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        Agenda agenda = agendaService.buscarAgendaPorId(id);
        if (agenda != null) {
            revisarPermiso(agenda.getEvento(), authentication);
            // dias en que si hay evento, con el nombre del dia (para ver cuales fines de semana se saltan)
            List<String> dias = new LinkedList<String>();
            for (LocalDate dia : agenda.getDiasDelEvento()) {
                dias.add(Utileria.formatoFechaConDia(dia));
            }
            model.addAttribute("dias", dias);
        }
        model.addAttribute("agenda", agenda);
        return "agenda/detalleAgenda";
    }

    // eliminar (borrado real)
    @GetMapping("/eliminaragenda")
    public String eliminar(@RequestParam("id") Integer id, Authentication authentication, RedirectAttributes attributes) {
        // Si el evento ya tiene personas inscritas o en lista de espera, su horario no se borra:
        // se quedarian registradas a un evento sin fecha. En ese caso se edita el horario
        Agenda agenda = agendaService.buscarAgendaPorId(id);
        if (agenda != null) {
            revisarPermiso(agenda.getEvento(), authentication);
            Integer idEvento = agenda.getEvento().getId();
            if (inscripcionService.contarInscritos(idEvento) > 0
                    || !inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.EN_LISTA_ESPERA).isEmpty()) {
                attributes.addFlashAttribute("error", "No se puede eliminar el horario de "
                        + agenda.getEvento().getTitulo() + " porque ya tiene personas inscritas. "
                        + "Si cambio la fecha, edita el horario; si ya no se hara, cancela el evento.");
                return "redirect:/agenda/listaragenda";
            }
        }
        agendaService.eliminarAgenda(id);
        System.out.println("Agenda eliminada: " + id);
        attributes.addFlashAttribute("msg", "Horario eliminado correctamente");
        return "redirect:/agenda/listaragenda";
    }
    // busquedas
    // Las 6 reutilizan la pagina de la lista, solo cambia la lista que mandamos.
    // @DateTimeFormat en el parametro le dice a Spring como convertir el texto
    // que manda el navegador ("2026-11-03" o "10:00") a LocalDate / LocalTime

    // 1) Fecha especifica -> /agenda/buscarporfecha?fecha=2026-11-03
    @GetMapping("/buscarporfecha")
    public String buscarPorFecha(@RequestParam("fecha") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha,
                                 Authentication authentication, Model model) {
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorFecha(fecha), authentication));
        model.addAttribute("busqueda", "fecha = " + Utileria.formatoFecha(fecha));
        return "agenda/listarAgenda";
    }

    // 2) Rango de fechas -> /agenda/buscarporrangofechas?fechaInicio=...&fechaFin=...
    @GetMapping("/buscarporrangofechas")
    public String buscarPorRangoFechas(
            @RequestParam("fechaInicio") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaInicio,
            @RequestParam("fechaFin") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaFin,
            Authentication authentication, Model model) {
        // Si las escribieron al reves (fin antes que inicio), las intercambiamos
        if (fechaFin.isBefore(fechaInicio)) {
            LocalDate temporal = fechaInicio;
            fechaInicio = fechaFin;
            fechaFin = temporal;
        }
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorRangoFechas(fechaInicio, fechaFin), authentication));
        model.addAttribute("busqueda", "fechas del " + Utileria.formatoFecha(fechaInicio) + " al " + Utileria.formatoFecha(fechaFin));
        return "agenda/listarAgenda";
    }

    // 3) Hora -> /agenda/buscarporhora?hora=11:00
    //    Muestra los horarios que estan ocurriendo a esa hora
    @GetMapping("/buscarporhora")
    public String buscarPorHora(@RequestParam("hora") @DateTimeFormat(pattern = "HH:mm") LocalTime hora,
                                Authentication authentication, Model model) {
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorHora(hora), authentication));
        model.addAttribute("busqueda", "horarios en curso a las " + hora);
        return "agenda/listarAgenda";
    }

    // 4) Rango de horas -> /agenda/buscarporrangohoras?horaDesde=09:00&horaHasta=13:00
    //    Muestra los horarios que empiezan dentro de ese rango
    @GetMapping("/buscarporrangohoras")
    public String buscarPorRangoHoras(
            @RequestParam("horaDesde") @DateTimeFormat(pattern = "HH:mm") LocalTime horaDesde,
            @RequestParam("horaHasta") @DateTimeFormat(pattern = "HH:mm") LocalTime horaHasta,
            Authentication authentication, Model model) {
        // Igual que con las fechas: si vienen al reves, se intercambian
        if (horaHasta.isBefore(horaDesde)) {
            LocalTime temporal = horaDesde;
            horaDesde = horaHasta;
            horaHasta = temporal;
        }
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorRangoHoras(horaDesde, horaHasta), authentication));
        model.addAttribute("busqueda", "horarios que inician entre " + horaDesde + " y " + horaHasta);
        return "agenda/listarAgenda";
    }

    // 5) Nombre del evento -> /agenda/buscarporevento?nombre=torneo
    @GetMapping("/buscarporevento")
    public String buscarPorEvento(@RequestParam("nombre") String nombre, Authentication authentication, Model model) {
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorNombreEvento(nombre), authentication));
        model.addAttribute("busqueda", "evento contiene \"" + nombre + "\"");
        return "agenda/listarAgenda";
    }

    // 6) Espacio -> /agenda/buscarporespacio?nombre=sala
    @GetMapping("/buscarporespacio")
    public String buscarPorEspacio(@RequestParam("nombre") String nombre, Authentication authentication, Model model) {
        model.addAttribute("listaAgenda", soloLosQuePuedeVer(agendaService.buscarPorEspacio(nombre), authentication));
        model.addAttribute("busqueda", "espacio contiene \"" + nombre + "\"");
        return "agenda/listarAgenda";
    }
    // metodos de apoyo

    // El organizador solo puede ver y manejar los horarios de sus eventos; si no, "No tienes acceso"
    private void revisarPermiso(Evento evento, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (!eventoService.puedeAdministrar(evento, yo)) {
            throw new AccessDeniedException("Este evento no es tuyo");
        }
    }

    // De una lista de horarios, deja solo los de eventos que el usuario puede administrar
    private List<Agenda> soloLosQuePuedeVer(List<Agenda> lista, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Agenda> visibles = new LinkedList<Agenda>();
        for (Agenda agenda : lista) {
            if (eventoService.puedeAdministrar(agenda.getEvento(), yo)) {
                visibles.add(agenda);
            }
        }
        return visibles;
    }

    // Manda los eventos, los espacios y los estados (OCUPADO / DISPONIBLE) para los <select>.
    // Para el <select> de eventos solo se mandan los del usuario que todavia no tienen horario
    // (cada evento tiene uno) y que no estan cancelados ni finalizados
    private void agregarCatalogos(Model model, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Evento> sinHorario = new LinkedList<Evento>();
        for (Evento evento : eventoService.buscarEventosQuePuedeAdministrar(yo)) {
            if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
                continue;
            }
            if (agendaService.buscarAgendaDeEvento(evento.getId()) == null) {
                sinHorario.add(evento);
            }
        }
        model.addAttribute("eventos", sinHorario);
        // Solo espacios activos y disponibles
        model.addAttribute("espacios", espacioService.buscarEspaciosDisponibles());
        model.addAttribute("estados", EstadoDisponibilidad.values());
    }

    // Cuando el formulario regresa con un error: si el evento venia fijo (al editar o desde el detalle
    // del evento), se vuelve a mostrar fijo y se conserva a donde regresar
    private void agregarCatalogosConEventoFijo(Model model, Agenda agenda, String volver, Authentication authentication) {
        if ((agenda.getId() != null || "evento".equals(volver) || "clima".equals(volver))
                && agenda.getEvento() != null && agenda.getEvento().getId() != null) {
            model.addAttribute("eventoFijo", eventoService.buscarEventoPorId(agenda.getEvento().getId()));
        }
        model.addAttribute("volver", volver);
        agregarCatalogos(model, authentication);
    }
}
