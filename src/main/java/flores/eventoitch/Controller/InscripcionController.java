package flores.eventoitch.Controller;

import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import flores.eventoitch.util.Pagina;
import jakarta.servlet.http.HttpServletRequest;

// Controlador de Inscripciones: registro a eventos, cupo y lista de espera.
// Todas sus rutas empiezan con /inscripcion
@Controller
@RequestMapping("/inscripcion")
public class InscripcionController {

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    @GetMapping("/listarinscripcion")
    public String listar(@RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        // el organizador solo ve las inscripciones de sus eventos
        List<Inscripcion> lista = soloLosQuePuedeVer(inscripcionService.buscarTodas(), authentication);
        mandarPagina(lista, pagina, request, model);
        return "inscripcion/listarInscripcion";
    }

    // crear
    // URL: /inscripcion/crearinscripcion
    //  - desde el menu Inscripciones: se eligen el evento y el participante
    //  - ?idEvento=3   (desde el evento): el evento queda fijo y solo se elige al participante
    //  - ?idUsuario=2  (desde Participantes): el participante queda fijo y solo se elige el evento
    // El participante ya no se elige de una lista con todos: se busca por nombre, apellido o numero de control.
    // El boton "Buscar" del formulario tambien llega aqui, con el texto en "buscar" y lo que ya estaba
    // elegido: el evento del <select> ("evento.id") y si el evento venia fijo ("eventoFijo")
    @GetMapping("/crearinscripcion")
    public String mostrarFormularioCrear(@RequestParam(value = "idEvento", required = false) Integer idEvento,
                                         @RequestParam(value = "idUsuario", required = false) Integer idUsuario,
                                         @RequestParam(value = "evento.id", required = false) Integer eventoElegido,
                                         @RequestParam(value = "eventoFijo", required = false) Boolean eventoFijo,
                                         @RequestParam(value = "buscar", required = false) String buscar,
                                         Authentication authentication, Model model) {
        // Al buscar, el evento fijo viaja en el campo oculto evento.id
        if (idEvento == null && Boolean.TRUE.equals(eventoFijo)) {
            idEvento = eventoElegido;
        }
        Inscripcion inscripcion = new Inscripcion();
        // objetos vacios para que th:field pueda llenar evento.id y estudiante.id (igual que en Eventos)
        Evento evento = new Evento();
        // si no es fijo, se conserva el evento que ya se habia elegido en el <select>
        evento.setId(idEvento != null ? idEvento : eventoElegido);
        Usuario usuario = new Usuario();
        usuario.setId(idUsuario);
        inscripcion.setEvento(evento);
        inscripcion.setEstudiante(usuario);
        model.addAttribute("inscripcion", inscripcion);
        if (idEvento != null) {
            revisarPermiso(eventoService.buscarEventoPorId(idEvento), authentication);
        }
        agregarCatalogos(model, idEvento, idUsuario, authentication);
        agregarResultados(model, buscar, evento.getId());
        return "inscripcion/formInscripcion";
    }

    // "eventoFijo" y "participanteFijo" llegan de campos ocultos del formulario:
    // dicen que dato no se podia cambiar, para volver a mostrarlo igual si hay un error.
    // El id del participante llega del boton "Inscribir" que se presiono en los resultados de la busqueda
    @PostMapping("/guardarinscripcion")
    public String guardar(Inscripcion inscripcion, BindingResult result, Model model,
                          @RequestParam(value = "eventoFijo", required = false) Boolean eventoFijo,
                          @RequestParam(value = "participanteFijo", required = false) Boolean participanteFijo,
                          @RequestParam(value = "buscar", required = false) String buscar,
                          Authentication authentication, RedirectAttributes attributes) {
        Integer idEvento = inscripcion.getEvento() != null ? inscripcion.getEvento().getId() : null;
        // el organizador solo inscribe personas en sus eventos
        if (idEvento != null) {
            revisarPermiso(eventoService.buscarEventoPorId(idEvento), authentication);
        }
        Integer idUsuario = inscripcion.getEstudiante() != null ? inscripcion.getEstudiante().getId() : null;
        Integer idEventoFijo = Boolean.TRUE.equals(eventoFijo) ? idEvento : null;
        Integer idUsuarioFijo = Boolean.TRUE.equals(participanteFijo) ? idUsuario : null;

        if (result.hasErrors()) {
            for (ObjectError error : result.getAllErrors()) {
                System.out.println("Ocurrio un error: " + error.getDefaultMessage());
            }
            agregarCatalogos(model, idEventoFijo, idUsuarioFijo, authentication);
            agregarResultados(model, buscar, idEvento);
            return "inscripcion/formInscripcion";
        }

        // El servicio valida todo y decide si queda INSCRITO o EN_LISTA_ESPERA
        String error = inscripcionService.inscribir(idEvento, idUsuario);
        if (error != null) {
            model.addAttribute("error", error);
            agregarCatalogos(model, idEventoFijo, idUsuarioFijo, authentication);
            // se vuelve a mostrar la misma busqueda para elegir a otra persona sin escribir de nuevo
            agregarResultados(model, buscar, idEvento);
            return "inscripcion/formInscripcion";
        }

    // Mensaje segun como quedo
        Inscripcion guardada = inscripcionService.buscarPorEventoYParticipante(idEvento, idUsuario);
        String nombre = guardada.getEstudiante().getNombre() + " " + guardada.getEstudiante().getApellidos();
        if (guardada.getEstado() == EstadoInscripcion.INSCRITO) {
            attributes.addFlashAttribute("msg", nombre + " quedo INSCRITO en " + guardada.getEvento().getTitulo());
        } else {
            attributes.addFlashAttribute("msg", "El cupo esta lleno: " + nombre + " quedo en lista de espera, posicion "
                    + inscripcionService.posicionEnListaEspera(guardada));
        }
        // Se regresa a la pagina de donde se vino: el panel del participante o las inscripciones del evento
        if (idUsuarioFijo != null) {
            return "redirect:/participante/panelparticipante/" + idUsuario;
        }
        return "redirect:/inscripcion/inscripcionesevento/" + idEvento;
    }

    // cancelar (dar de baja)
    // No se borra: cambia a CANCELADO. "origen" dice a que pagina regresar
    @GetMapping("/cancelarinscripcion")
    public String cancelar(@RequestParam("id") Integer id,
                           @RequestParam(value = "origen", required = false) String origen,
                           Authentication authentication, RedirectAttributes attributes) {
        Inscripcion inscripcion = inscripcionService.buscarPorId(id);
        if (inscripcion == null) {
            return "redirect:/inscripcion/listarinscripcion";
        }
        revisarPermiso(inscripcion.getEvento(), authentication);
        // Guardo los ids antes, porque despues de cancelar la necesito para regresar
        Integer idEvento = inscripcion.getEvento().getId();
        Integer idUsuario = inscripcion.getEstudiante().getId();

        String error = inscripcionService.cancelar(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Inscripcion cancelada. Si liberaba un lugar, ya lo ocupo el primero de la lista de espera");
        }

        if ("participante".equals(origen)) {
            return "redirect:/participante/panelparticipante/" + idUsuario;
        }
        if ("evento".equals(origen)) {
            return "redirect:/inscripcion/inscripcionesevento/" + idEvento;
        }
        return "redirect:/inscripcion/listarinscripcion";
    }

    // inscripciones de un evento
    // Inscritos, lista de espera (con su posicion) y los demas (cancelados / sin cupo)
    @GetMapping("/inscripcionesevento/{idEvento}")
    public String verInscripcionesDeEvento(@PathVariable("idEvento") Integer idEvento, Authentication authentication,
                                           Model model) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null) {
            return "redirect:/evento/listarevento";
        }
        revisarPermiso(evento, authentication);
        model.addAttribute("evento", evento);
        model.addAttribute("agenda", agendaService.buscarAgendaDeEvento(idEvento));
        // para mostrar el boton "Inscribir participante" solo si todavia se puede
        model.addAttribute("aceptaInscripciones", inscripcionService.aceptaInscripciones(evento));
        model.addAttribute("inscritos", inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.INSCRITO));
        model.addAttribute("espera", inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.EN_LISTA_ESPERA));
        // Solicitudes de docentes, invitados u organizadores que esperan respuesta
        model.addAttribute("solicitudes", inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.SOLICITADA));

        List<Inscripcion> otras = new LinkedList<Inscripcion>();
        otras.addAll(inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.SIN_CUPO));
        otras.addAll(inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.CANCELADO));
        otras.addAll(inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.RECHAZADA));
        model.addAttribute("otras", otras);
        return "inscripcion/inscripcionesEvento";
    }

    // lista de espera
    // Los que esperan lugar en los eventos que el usuario puede administrar, con su posicion
    @GetMapping("/listaespera")
    public String verListaEspera(Authentication authentication, Model model) {
        List<Inscripcion> lista = soloLosQuePuedeVer(inscripcionService.buscarListaEspera(), authentication);
        model.addAttribute("listaEspera", lista);
        model.addAttribute("posiciones", calcularPosiciones(lista));
        return "inscripcion/listaEspera";
    }

    // solicitudes
    // Docentes, invitados y organizadores no se inscriben directo: mandan una solicitud.
    // Aqui el organizador (de sus eventos) o el administrador (de todos) las acepta o las rechaza

    @GetMapping("/solicitudes")
    public String verSolicitudes(Authentication authentication, Model model) {
        model.addAttribute("solicitudes", soloLosQuePuedeVer(inscripcionService.buscarSolicitudesPendientes(), authentication));
        return "inscripcion/solicitudes";
    }

    // "origen" = "evento" cuando se acepto desde las inscripciones del evento
    @GetMapping("/aceptarsolicitud")
    public String aceptarSolicitud(@RequestParam("id") Integer id,
                                   @RequestParam(value = "origen", required = false) String origen,
                                   Authentication authentication, RedirectAttributes attributes) {
        Inscripcion inscripcion = inscripcionService.buscarPorId(id);
        if (inscripcion == null) {
            return "redirect:/inscripcion/solicitudes";
        }
        revisarPermiso(inscripcion.getEvento(), authentication);
        String error = inscripcionService.aceptarSolicitud(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Solicitud aceptada: " + inscripcion.getEstudiante().getNombre()
                    + " quedó " + inscripcion.getEstado());
        }
        if ("evento".equals(origen)) {
            return "redirect:/inscripcion/inscripcionesevento/" + inscripcion.getEvento().getId();
        }
        return "redirect:/inscripcion/solicitudes";
    }

    @GetMapping("/rechazarsolicitud")
    public String rechazarSolicitud(@RequestParam("id") Integer id,
                                    @RequestParam(value = "origen", required = false) String origen,
                                    Authentication authentication, RedirectAttributes attributes) {
        Inscripcion inscripcion = inscripcionService.buscarPorId(id);
        if (inscripcion == null) {
            return "redirect:/inscripcion/solicitudes";
        }
        revisarPermiso(inscripcion.getEvento(), authentication);
        String error = inscripcionService.rechazarSolicitud(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Solicitud rechazada; se le avisó a " + inscripcion.getEstudiante().getNombre());
        }
        if ("evento".equals(origen)) {
            return "redirect:/inscripcion/inscripcionesevento/" + inscripcion.getEvento().getId();
        }
        return "redirect:/inscripcion/solicitudes";
    }

    // busquedas

    // URL: /inscripcion/buscarporevento?nombre=torneo
    @GetMapping("/buscarporevento")
    public String buscarPorEvento(@RequestParam("nombre") String nombre,
                                  @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                                  Authentication authentication, Model model) {
        List<Inscripcion> lista = soloLosQuePuedeVer(inscripcionService.buscarPorNombreEvento(nombre), authentication);
        mandarPagina(lista, pagina, request, model);
        model.addAttribute("busqueda", "evento contiene \"" + nombre + "\"");
        return "inscripcion/listarInscripcion";
    }

    // URL: /inscripcion/buscarporparticipante?nombre=ana
    @GetMapping("/buscarporparticipante")
    public String buscarPorParticipante(@RequestParam("nombre") String nombre,
                                        @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                                        Authentication authentication, Model model) {
        List<Inscripcion> lista = soloLosQuePuedeVer(inscripcionService.buscarPorNombreParticipante(nombre), authentication);
        mandarPagina(lista, pagina, request, model);
        model.addAttribute("busqueda", "participante contiene \"" + nombre + "\"");
        return "inscripcion/listarInscripcion";
    }

    // metodos de apoyo

    // Manda a la vista solo las 25 inscripciones de la pagina que se esta viendo.
    // La posicion en la lista de espera y si se puede dar de baja se calculan solo para esas 25
    private void mandarPagina(List<Inscripcion> lista, int pagina, HttpServletRequest request, Model model) {
        Pagina<Inscripcion> paginaActual = Pagina.de(lista, pagina, request);
        model.addAttribute("listaInscripcion", paginaActual.getElementos());
        model.addAttribute("pagina", paginaActual);
        model.addAttribute("posiciones", calcularPosiciones(paginaActual.getElementos()));
        model.addAttribute("bajas", calcularBajas(paginaActual.getElementos()));
    }

    // El organizador solo puede manejar las inscripciones de sus eventos; si no, "No tienes acceso"
    private void revisarPermiso(Evento evento, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (!eventoService.puedeAdministrar(evento, yo)) {
            throw new AccessDeniedException("Este evento no es tuyo");
        }
    }

    // De una lista de inscripciones, deja solo las de eventos que el usuario puede administrar
    private List<Inscripcion> soloLosQuePuedeVer(List<Inscripcion> lista, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Inscripcion> visibles = new LinkedList<Inscripcion>();
        for (Inscripcion inscripcion : lista) {
            if (eventoService.puedeAdministrar(inscripcion.getEvento(), yo)) {
                visibles.add(inscripcion);
            }
        }
        return visibles;
    }

    // Prepara lo que necesita el formulario:
    //  - si viene idEventoFijo, manda ese evento como "eventoFijo" (se muestra sin poder cambiarlo)
    //  - si viene idUsuarioFijo, manda esa persona como "participanteFijo"
    //  - para el <select> de eventos: solo los que todavia reciben inscripciones, quitando
    //    los eventos donde la persona fija ya esta registrada
    //    (los participantes ya no van en un <select>: se buscan con agregarResultados)
    private void agregarCatalogos(Model model, Integer idEventoFijo, Integer idUsuarioFijo, Authentication authentication) {
        if (idEventoFijo != null) {
            model.addAttribute("eventoFijo", eventoService.buscarEventoPorId(idEventoFijo));
        }
        if (idUsuarioFijo != null) {
            model.addAttribute("participanteFijo", usuarioService.buscarUsuarioPorId(idUsuarioFijo));
        }

        // el organizador solo puede elegir sus eventos
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Evento> eventos = new LinkedList<Evento>();
        for (Evento evento : eventoService.buscarEventosQuePuedeAdministrar(yo)) {
            if (!inscripcionService.aceptaInscripciones(evento)) {
                continue;
            }
            if (idUsuarioFijo != null && inscripcionService.estaRegistrado(evento.getId(), idUsuarioFijo)) {
                continue;
            }
            eventos.add(evento);
        }
        model.addAttribute("eventos", eventos);
    }

    // Resultados del buscador de participantes: los que coinciden con el texto y, si ya hay un evento
    // elegido, cuales ya estan registrados en el (salen marcados y sin boton para inscribir)
    private void agregarResultados(Model model, String buscar, Integer idEvento) {
        if (buscar == null || buscar.isBlank()) {
            return;
        }
        List<Usuario> resultados = usuarioService.buscarParticipantes(buscar);
        // id del participante -> si ya esta registrado en el evento
        Map<Integer, Boolean> registrados = new HashMap<Integer, Boolean>();
        for (Usuario usuario : resultados) {
            registrados.put(usuario.getId(),
                    idEvento != null && inscripcionService.estaRegistrado(idEvento, usuario.getId()));
        }
        model.addAttribute("buscar", buscar.trim());
        model.addAttribute("resultados", resultados);
        model.addAttribute("registrados", registrados);
    }

    // id de la inscripcion -> si todavia se puede dar de baja (para mostrar u ocultar el boton)
    private Map<Integer, Boolean> calcularBajas(List<Inscripcion> lista) {
        Map<Integer, Boolean> bajas = new HashMap<Integer, Boolean>();
        for (Inscripcion inscripcion : lista) {
            bajas.put(inscripcion.getId(), inscripcionService.sePuedeDarDeBaja(inscripcion));
        }
        return bajas;
    }

    // Un Map guarda pares clave -> valor. Aqui: id de la inscripcion -> posicion en la lista de espera.
    // En la vista se lee con ${posiciones.get(tmpInscripcion.id)}
    private Map<Integer, Integer> calcularPosiciones(List<Inscripcion> lista) {
        Map<Integer, Integer> posiciones = new HashMap<Integer, Integer>();
        for (Inscripcion inscripcion : lista) {
            posiciones.put(inscripcion.getId(), inscripcionService.posicionEnListaEspera(inscripcion));
        }
        return posiciones;
    }
}
