package flores.eventoitch.Controller;
import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Categoria;
import flores.eventoitch.Model.Espacio;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.ICategoriaService;
import flores.eventoitch.service.IClimaService;
import flores.eventoitch.service.IConstanciaService;
import flores.eventoitch.service.IEspacioService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedList;
import java.util.List;

// Controlador del modulo de Eventos (el modulo principal).
// Todas sus rutas empiezan con /evento
@Controller
@RequestMapping("/evento")
public class EventoController {

    @Autowired
    private IEventoService eventoService;

    // Los otros servicios los necesitamos para llenar los <select> del formulario
    @Autowired
    private ICategoriaService categoriaService;

    @Autowired
    private IEspacioService espacioService;

    @Autowired
    private IUsuarioService usuarioService;
    // Para mostrar los horarios del evento en su detalle
    @Autowired
    private IAgendaService agendaService;

    // Para avisar a los inscritos cuando el evento cambia y para los contadores del detalle
    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IConstanciaService constanciaService;

    // Para mostrar el pronostico y la alerta de clima en el detalle
    @Autowired
    private IClimaService climaService;

    // listar
    // El administrador ve todos los eventos; el organizador, solo los suyos
    @GetMapping("/listarevento")
    public String listar(Authentication authentication, Model model) {
        Usuario yo = usuarioSesion(authentication);
        model.addAttribute("listaEvento", eventoService.buscarEventosQuePuedeAdministrar(yo));
        return "evento/listarEvento";
    }

    // Carpeta donde se guardan las imagenes (la misma de los espacios y los usuarios)
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // crear
    // URL: /evento/creareventos -> muestra el formulario vacio
    @GetMapping("/creareventos")
    public String mostrarFormularioCrear(Authentication authentication, Model model) {
        Evento evento = new Evento();
        // objetos vacios para que th:field pueda llenar categoria.id, espacio.id y organizador.id;
        // sin ellos Thymeleaf no encuentra donde poner el id elegido en cada <select>
        evento.setCategoria(new Categoria());
        evento.setEspacio(new Espacio());
        evento.setOrganizador(new Usuario());
        // El organizador crea eventos a su nombre (en el formulario su nombre sale fijo)
        Usuario yo = usuarioSesion(authentication);
        if (yo.esTipo(TipoUsuario.ORGANIZADOR)) {
            evento.setOrganizador(yo);
        }
        model.addAttribute("evento", evento);
        agregarCatalogos(model);
        return "evento/formEvento";
    }

    // Recibe el formulario de crear y de editar (es el mismo formulario)
    // id vacio -> INSERT | id con valor (campo oculto) -> UPDATE
    @PostMapping("/guardarevento")
    public String guardar(Evento evento, BindingResult result, Model model, Authentication authentication,
                          RedirectAttributes attributes,
                          @RequestParam(value = "archivoImagen", required = false) MultipartFile multiPart,
                          @RequestParam(value = "quitarImagen", required = false) Boolean quitarImagen) {
        if (result.hasErrors()) {
            for (ObjectError error : result.getAllErrors()) {
                System.out.println("Ocurrio un error: " + error.getDefaultMessage());
            }
            agregarCatalogos(model);
            return "evento/formEvento";
        }

        // El organizador solo puede editar sus eventos, y los eventos que crea quedan a su nombre
        Usuario yo = usuarioSesion(authentication);
        if (evento.getId() != null && !eventoService.puedeAdministrar(eventoService.buscarEventoPorId(evento.getId()), yo)) {
            throw new AccessDeniedException("Solo puedes editar tus propios eventos");
        }
        if (yo.esTipo(TipoUsuario.ORGANIZADOR)) {
            evento.setOrganizador(yo);
        }

        // la imagen que ya tenia el evento se toma de la base de datos, no del formulario
        String imagenAnterior = null;
        if (evento.getId() != null) {
            Evento guardado = eventoService.buscarEventoPorId(evento.getId());
            if (guardado != null) {
                imagenAnterior = guardado.getImagen();
            }
        }
        evento.setImagen(imagenAnterior);

        // trim() quita los espacios del inicio y del final del titulo (igual que en Categorias y Espacios)
        if (evento.getTitulo() == null || evento.getTitulo().isBlank()) {
            model.addAttribute("error", "El titulo es obligatorio");
            agregarCatalogos(model);
            return "evento/formEvento";
        }
        evento.setTitulo(evento.getTitulo().trim());

        // Al editar guardo como estaba el evento antes de cambiarlo (estado y cupo),
        // para saber despues a quien avisar y si entran los de la lista de espera.
        // Se copian a variables porque al guardar, el objeto que viene de la BD se actualiza
        EstadoEvento estadoAnterior = null;
        Integer cupoAnterior = null;
        if (evento.getId() != null) {
            Evento anterior = eventoService.buscarEventoPorId(evento.getId());
            if (anterior != null) {
                estadoAnterior = anterior.getEstado();
                cupoAnterior = anterior.getCupoMaximo();
            }

            // El cupo no puede quedar por debajo de los que ya estan inscritos
            long inscritos = inscripcionService.contarInscritos(evento.getId());
            if (evento.getCupoMaximo() != null && evento.getCupoMaximo() < inscritos) {
                model.addAttribute("error", "Ya hay " + inscritos + " personas inscritas; el cupo no puede ser menor a "
                        + inscritos);
                agregarCatalogos(model);
                return "evento/formEvento";
            }

            // Solo se puede marcar FINALIZADO cuando ya paso el ultimo dia a la hora de fin
            Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
            if (evento.getEstado() == EstadoEvento.FINALIZADO && agenda != null && !agenda.isYaTermino()) {
                model.addAttribute("error", "El evento todavia no termina (termina el " + Utileria.formatoFecha(agenda.getFechaFin())
                        + " a las " + agenda.getHoraFin() + "); no se puede marcar como FINALIZADO");
                agregarCatalogos(model);
                return "evento/formEvento";
            }
        }

        // Imagen del evento (opcional): si suben una nueva se guarda en disco;
        // si marcan "quitar imagen" vuelve a verse la foto del espacio
        boolean imagenCambio = false;
        if (multiPart != null && !multiPart.isEmpty()) {
            String nombreImagen = Utileria.guardarArchivo(multiPart, rutaImagenes);
            if (nombreImagen != null) {
                evento.setImagen(nombreImagen);
                imagenCambio = true;
            }
        } else if (Boolean.TRUE.equals(quitarImagen) && imagenAnterior != null) {
            evento.setImagen(null);
            imagenCambio = true;
        }

        // El servicio regresa null si todo bien, o el texto del error
        String error = eventoService.guardarEvento(evento);
        if (error != null) {
            // no se guardo: se borra la imagen que se acaba de subir y el evento regresa a la anterior
            if (imagenCambio && evento.getImagen() != null) {
                Utileria.eliminarArchivo(evento.getImagen(), rutaImagenes);
            }
            evento.setImagen(imagenAnterior);
            model.addAttribute("error", error);
            agregarCatalogos(model);
            return "evento/formEvento";
        }

        // la imagen anterior se borra de la carpeta solo si el evento se guardo sin errores
        if (imagenCambio) {
            Utileria.eliminarArchivo(imagenAnterior, rutaImagenes);
        }

        // Si se cancelo, reprogramo, cambio de lugar o subio el cupo: avisos y lista de espera
        if (estadoAnterior != null) {
            inscripcionService.actualizarPorCambioDeEvento(evento, estadoAnterior, cupoAnterior);
        }

        System.out.println("Evento guardado: " + evento);
        attributes.addFlashAttribute("msg", "Evento guardado correctamente");
        return "redirect:/evento/listarevento";
    }

    // editar
    @GetMapping("/editarevento/{id}")
    public String mostrarFormularioEditar(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        Evento evento = eventoService.buscarEventoPorId(id);
        if (evento == null) {
            return "redirect:/evento/listarevento";
        }
        revisarPermiso(evento, authentication);
        model.addAttribute("evento", evento);
        agregarCatalogos(model);
        // se reutiliza el mismo formulario de alta, ya con los datos cargados
        return "evento/formEvento";
    }

    // detalle
    @GetMapping("/detalleevento/{id}")
    public String verDetalle(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        Evento evento = eventoService.buscarEventoPorId(id);
        model.addAttribute("evento", evento);
        if (evento != null) {
            revisarPermiso(evento, authentication);
            // El horario del evento y los contadores de inscripciones y constancias
            model.addAttribute("agenda", agendaService.buscarAgendaDeEvento(id));
            model.addAttribute("totalInscritos", inscripcionService.contarInscritos(id));
            model.addAttribute("totalEspera",
                    inscripcionService.buscarPorEventoYEstado(id, EstadoInscripcion.EN_LISTA_ESPERA).size());
            model.addAttribute("totalConstancias", constanciaService.buscarPorEvento(id).size());
            model.addAttribute("totalSolicitudes",
                    inscripcionService.buscarPorEventoYEstado(id, EstadoInscripcion.SOLICITADA).size());
            // Clima (solo importa si es al aire libre)
            model.addAttribute("pronostico", climaService.buscarPorEvento(id));
            model.addAttribute("alertaClima", climaService.tieneAlerta(id));
            // para mostrar el boton "Inscribir participante" solo si todavia se puede
            model.addAttribute("aceptaInscripciones", inscripcionService.aceptaInscripciones(evento));
        }
        return "evento/detalleEvento";
    }

    // eliminar (borrado real)
    // Los eventos no llevan estatus activo/inactivo, por eso aqui si se borra de la BD
    @GetMapping("/eliminarevento")
    public String eliminar(@RequestParam("id") Integer id, Authentication authentication, RedirectAttributes attributes) {
        Evento evento = eventoService.buscarEventoPorId(id);
        if (evento != null) {
            revisarPermiso(evento, authentication);
        }
        System.out.println("El evento eliminado es: " + id);
        try {
            eventoService.eliminarEvento(id);
            // si tenia imagen propia, tambien se borra de la carpeta
            if (evento != null) {
                Utileria.eliminarArchivo(evento.getImagen(), rutaImagenes);
            }
            attributes.addFlashAttribute("msg", "Evento eliminado correctamente");
        } catch (DataIntegrityViolationException e) {
            // el evento tiene horario o inscripciones (llaves foraneas), asi que MySQL no deja borrarlo
            attributes.addFlashAttribute("error",
                    "No se puede eliminar el evento porque tiene horario en la Agenda o personas inscritas. "
                            + "Si ya no se va a realizar, cambialo a CANCELADO.");
        }
        return "redirect:/evento/listarevento";
    }

    // busquedas
    // Las 3 reutilizan la pagina de la lista, solo cambia la lista que mandamos

    // URL: /evento/buscarporid?id=3
    @GetMapping("/buscarporid")
    public String buscarPorId(@RequestParam("id") Integer id, Authentication authentication, Model model) {
        // findById regresa un evento (o null); la pagina espera una lista
        List<Evento> lista = new LinkedList<Evento>();
        Evento evento = eventoService.buscarEventoPorId(id);
        if (evento != null) {
            lista.add(evento);
        }
        model.addAttribute("listaEvento", soloLosQuePuedeVer(lista, authentication));
        model.addAttribute("busqueda", "ID = " + id);
        return "evento/listarEvento";
    }

    // URL: /evento/buscarpornombre?nombre=torneo
    @GetMapping("/buscarpornombre")
    public String buscarPorNombre(@RequestParam("nombre") String nombre, Authentication authentication, Model model) {
        // El "nombre" del evento es su atributo titulo
        model.addAttribute("listaEvento", soloLosQuePuedeVer(eventoService.buscarEventosPorTitulo(nombre), authentication));
        model.addAttribute("busqueda", "nombre contiene \"" + nombre + "\"");
        return "evento/listarEvento";
    }

    // URL: /evento/buscarporlugar?lugar=sala
    @GetMapping("/buscarporlugar")
    public String buscarPorLugar(@RequestParam("lugar") String lugar, Authentication authentication, Model model) {
        // Busca por el nombre del espacio donde se hace el evento
        model.addAttribute("listaEvento", soloLosQuePuedeVer(eventoService.buscarEventosPorLugar(lugar), authentication));
        model.addAttribute("busqueda", "lugar contiene \"" + lugar + "\"");
        return "evento/listarEvento";
    }
    // metodos de apoyo

    // El usuario que inicio sesion
    private Usuario usuarioSesion(Authentication authentication) {
        return usuarioService.buscarPorUsername(authentication.getName());
    }

    // El organizador solo puede ver y manejar sus eventos; si no, ve la pagina "No tienes acceso"
    private void revisarPermiso(Evento evento, Authentication authentication) {
        if (!eventoService.puedeAdministrar(evento, usuarioSesion(authentication))) {
            throw new AccessDeniedException("Este evento no es tuyo");
        }
    }

    // De una lista de eventos, deja solo los que el usuario puede administrar (para las busquedas)
    private List<Evento> soloLosQuePuedeVer(List<Evento> lista, Authentication authentication) {
        Usuario yo = usuarioSesion(authentication);
        List<Evento> visibles = new LinkedList<Evento>();
        for (Evento evento : lista) {
            if (eventoService.puedeAdministrar(evento, yo)) {
                visibles.add(evento);
            }
        }
        return visibles;
    }

    // Manda a la vista todo lo que necesitan los <select>
    private void agregarCatalogos(Model model) {
        model.addAttribute("categorias", categoriaService.buscarTodasCategoria());
        // Solo espacios activos y disponibles: no se puede registrar un evento
        // en un lugar eliminado o en mantenimiento
        model.addAttribute("espacios", espacioService.buscarEspaciosDisponibles());
        model.addAttribute("organizadores", usuarioService.buscarOrganizadores());
        model.addAttribute("estados", EstadoEvento.values());
    }
}