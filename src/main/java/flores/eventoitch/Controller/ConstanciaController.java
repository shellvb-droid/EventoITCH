package flores.eventoitch.Controller;

import flores.eventoitch.Model.Constancia;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IConstanciaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedList;
import java.util.List;
import flores.eventoitch.util.Pagina;
import jakarta.servlet.http.HttpServletRequest;

// Controlador de Constancias (PDF con OpenPDF). Todas sus rutas empiezan con /constancia
@Controller
@RequestMapping("/constancia")
public class ConstanciaController {

    @Autowired
    private IConstanciaService constanciaService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    @GetMapping("/listarconstancia")
    public String listar(@RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        // el organizador solo ve las constancias de sus eventos
        mandarPagina(soloLasQuePuedeVer(constanciaService.buscarTodas(), authentication), pagina, request, model);
        return "constancia/listarConstancia";
    }

    // generar
    // Boton "Generar constancias" del detalle de un evento FINALIZADO
    // URL: /constancia/generarconstancias?idEvento=3
    @GetMapping("/generarconstancias")
    public String generar(@RequestParam("idEvento") Integer idEvento, Authentication authentication,
                          RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (!eventoService.puedeAdministrar(eventoService.buscarEventoPorId(idEvento), yo)) {
            throw new AccessDeniedException("Este evento no es tuyo");
        }
        String error = constanciaService.revisarSiSePuedenGenerar(idEvento);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
            return "redirect:/evento/detalleevento/" + idEvento;
        }

        List<Constancia> nuevas = constanciaService.generarConstanciasDeEvento(idEvento);
        // Cuantos inscritos hay y cuantos ya tienen constancia (los que faltan no asistieron todos los dias)
        long inscritos = inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.INSCRITO).size();
        long conConstancia = constanciaService.buscarPorEvento(idEvento).size();
        attributes.addFlashAttribute("msg", "Constancias nuevas: " + nuevas.size() + ". Ya tienen constancia "
                + conConstancia + " de " + inscritos + " inscritos. Sin la asistencia minima: "
                + (inscritos - conConstancia) + ".");
        return "redirect:/evento/detalleevento/" + idEvento;
    }

    // vista previa
    // Pagina con la constancia adentro y los botones Descargar y Regresar (la misma pagina que usan los reportes)
    @GetMapping("/vistapreviaconstancia/{id}")
    public String vistaPrevia(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        Constancia constancia = constanciaService.buscarPorId(id);
        if (constancia == null) {
            throw new AccessDeniedException("Esa constancia no existe");
        }
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        revisarPermiso(constancia, yo);
        model.addAttribute("titulo", "Constancia " + constancia.getFolioUnico());
        model.addAttribute("urlPdf", "/constancia/descargarconstancia/" + id + "?descargar=false");
        model.addAttribute("urlDescargar", "/constancia/descargarconstancia/" + id);
        // Regresa a la lista de donde vino: el participante a "Mis constancias"; el organizador y el administrador, a Constancias
        if (constancia.getEstudiante().getId().equals(yo.getId())) {
            model.addAttribute("urlRegresar", "/mi/constancias");
        } else {
            model.addAttribute("urlRegresar", "/constancia/listarconstancia");
        }
        return "pdf/vistaPrevia";
    }

    // descargar
    // Regresa el PDF guardado en la carpeta de constancias.
    // La descarga el dueno de la constancia, el organizador del evento o el administrador.
    // Con descargar=false se muestra en el navegador (es lo que usa la vista previa)
    @GetMapping("/descargarconstancia/{id}")
    public ResponseEntity<byte[]> descargar(@PathVariable("id") Integer id,
                                            @RequestParam(value = "descargar", defaultValue = "true") boolean descargar,
                                            Authentication authentication) {
        Constancia constancia = constanciaService.buscarPorId(id);
        if (constancia == null) {
            return ResponseEntity.notFound().build();
        }
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        revisarPermiso(constancia, yo);
        byte[] pdf = constanciaService.obtenerPdf(constancia);
        if (pdf == null) {
            return ResponseEntity.notFound().build();
        }
        // "attachment" hace que el navegador descargue el archivo; "inline" lo muestra sin descargarlo
        String modo = descargar ? "attachment" : "inline";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        modo + "; filename=\"" + constancia.getUrlDocumentoPDF() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    // La constancia la ve el dueno, el organizador del evento o el administrador
    private void revisarPermiso(Constancia constancia, Usuario yo) {
        if (!constancia.getEstudiante().getId().equals(yo.getId())
                && !eventoService.puedeAdministrar(constancia.getEvento(), yo)) {
            throw new AccessDeniedException("Esa constancia no es tuya");
        }
    }

    // busquedas

    @GetMapping("/buscarporfolio")
    public String buscarPorFolio(@RequestParam("folio") String folio,
                         @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        mandarPagina(soloLasQuePuedeVer(constanciaService.buscarPorFolio(folio), authentication), pagina, request, model);
        model.addAttribute("busqueda", "folio contiene \"" + folio + "\"");
        return "constancia/listarConstancia";
    }

    @GetMapping("/buscarporparticipante")
    public String buscarPorParticipante(@RequestParam("nombre") String nombre,
                         @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        mandarPagina(soloLasQuePuedeVer(constanciaService.buscarPorNombreParticipante(nombre), authentication), pagina, request, model);
        model.addAttribute("busqueda", "participante contiene \"" + nombre + "\"");
        return "constancia/listarConstancia";
    }

    @GetMapping("/buscarporevento")
    public String buscarPorEvento(@RequestParam("nombre") String nombre,
                         @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        mandarPagina(soloLasQuePuedeVer(constanciaService.buscarPorNombreEvento(nombre), authentication), pagina, request, model);
        model.addAttribute("busqueda", "evento contiene \"" + nombre + "\"");
        return "constancia/listarConstancia";
    }

    // Manda a la vista solo las 25 constancias de la pagina que se esta viendo
    private void mandarPagina(List<Constancia> lista, int pagina, HttpServletRequest request, Model model) {
        Pagina<Constancia> paginaActual = Pagina.de(lista, pagina, request);
        model.addAttribute("listaConstancia", paginaActual.getElementos());
        model.addAttribute("pagina", paginaActual);
    }

    // De una lista de constancias, deja solo las de eventos que el usuario puede administrar
    private List<Constancia> soloLasQuePuedeVer(List<Constancia> lista, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        List<Constancia> visibles = new LinkedList<Constancia>();
        for (Constancia constancia : lista) {
            if (eventoService.puedeAdministrar(constancia.getEvento(), yo)) {
                visibles.add(constancia);
            }
        }
        return visibles;
    }
}
