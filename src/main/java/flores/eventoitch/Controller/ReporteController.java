package flores.eventoitch.Controller;

import flores.eventoitch.Model.Reporte;
import flores.eventoitch.Model.TipoReporte;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IReporteService;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.GeneradorPdf;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

// Reportes. Organizador (de sus eventos) y administrador (de todos).
// Todas sus rutas empiezan con /reporte
@Controller
@RequestMapping("/reporte")
public class ReporteController {

    @Autowired
    private IReporteService reporteService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    // El buscador (vacio) y la lista de reportes guardados
    @GetMapping("/listarreporte")
    public String listar(Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        // Por defecto, el mes actual: del dia 1 al ultimo dia del mes
        LocalDate hoy = LocalDate.now();
        llenarBuscador(model, yo, TipoReporte.ASISTENCIA_POR_EVENTO, hoy.withDayOfMonth(1),
                hoy.withDayOfMonth(hoy.lengthOfMonth()), "", "", "");
        return "reporte/listarReporte";
    }

    // buscar
    // Arma el reporte con las fechas y los filtros y lo muestra en la misma pagina (sin guardarlo).
    // URL: /reporte/buscar?tipo=ASISTENCIA_POR_EVENTO&desde=2026-11-01&hasta=2026-11-20&evento=&categoria=&organizador=
    @GetMapping("/buscar")
    public String buscar(@RequestParam("tipo") TipoReporte tipo,
                         @RequestParam("desde") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate desde,
                         @RequestParam("hasta") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate hasta,
                         @RequestParam(value = "evento", defaultValue = "") String evento,
                         @RequestParam(value = "categoria", defaultValue = "") String categoria,
                         @RequestParam(value = "organizador", defaultValue = "") String organizador,
                         Authentication authentication, Model model, HttpServletRequest request) {
        // Si las escribieron al reves, se intercambian (igual que en las busquedas de la Agenda)
        if (hasta.isBefore(desde)) {
            LocalDate temporal = desde;
            desde = hasta;
            hasta = temporal;
        }
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Reporte reporte = reporteService.generar(tipo, desde, hasta, evento, categoria, organizador, yo);
        llenarBuscador(model, yo, tipo, desde, hasta, evento, categoria, organizador);
        model.addAttribute("reporte", reporte);
        // Los mismos parametros de la busqueda (lo que va despues del ? en la URL) para el boton de vista previa del PDF
        model.addAttribute("parametros", request.getQueryString());
        return "reporte/listarReporte";
    }

    // guardar
    // Boton "Guardar reporte" de los resultados: vuelve a armar el reporte con los mismos filtros y lo guarda
    @PostMapping("/guardar")
    public String guardar(@RequestParam("tipo") TipoReporte tipo,
                          @RequestParam("desde") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate desde,
                          @RequestParam("hasta") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate hasta,
                          @RequestParam(value = "evento", defaultValue = "") String evento,
                          @RequestParam(value = "categoria", defaultValue = "") String categoria,
                          @RequestParam(value = "organizador", defaultValue = "") String organizador,
                          Authentication authentication, RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Reporte reporte = reporteService.generar(tipo, desde, hasta, evento, categoria, organizador, yo);
        reporteService.guardar(reporte);
        attributes.addFlashAttribute("msg", "Reporte guardado. Ya aparece en la lista de reportes guardados.");
        return "redirect:/reporte/verreporte/" + reporte.getId();
    }

    // ver un reporte guardado
    @GetMapping("/verreporte/{id}")
    public String ver(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        model.addAttribute("reporte", revisarPermiso(id, authentication));
        return "reporte/verReporte";
    }

    // pdf
    // Vista previa: una pagina con el PDF adentro y los botones Descargar y Regresar.
    // El PDF es de la busqueda que se esta viendo (con los mismos parametros)
    @GetMapping("/vistaprevia")
    public String vistaPrevia(Model model, HttpServletRequest request) {
        String parametros = request.getQueryString();
        model.addAttribute("titulo", "Vista previa del reporte");
        model.addAttribute("urlPdf", "/reporte/pdf?" + parametros);
        model.addAttribute("urlDescargar", "/reporte/pdf?" + parametros + "&descargar=true");
        model.addAttribute("urlRegresar", "/reporte/buscar?" + parametros);
        return "pdf/vistaPrevia";
    }

    // El PDF de una busqueda (sin guardarla). Con descargar=true se descarga; si no, se muestra en la pagina
    @GetMapping("/pdf")
    public ResponseEntity<byte[]> pdfBusqueda(@RequestParam("tipo") TipoReporte tipo,
                                              @RequestParam("desde") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate desde,
                                              @RequestParam("hasta") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate hasta,
                                              @RequestParam(value = "evento", defaultValue = "") String evento,
                                              @RequestParam(value = "categoria", defaultValue = "") String categoria,
                                              @RequestParam(value = "organizador", defaultValue = "") String organizador,
                                              @RequestParam(value = "descargar", defaultValue = "false") boolean descargar,
                                              Authentication authentication) {
        if (hasta.isBefore(desde)) {
            LocalDate temporal = desde;
            desde = hasta;
            hasta = temporal;
        }
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Reporte reporte = reporteService.generar(tipo, desde, hasta, evento, categoria, organizador, yo);
        String archivo = "Reporte-" + desde + "-al-" + hasta + ".pdf";
        return respuestaPdf(GeneradorPdf.generarReporte(reporte), archivo, descargar);
    }

    // Vista previa de un reporte guardado
    @GetMapping("/vistapreviareporte/{id}")
    public String vistaPreviaGuardado(@PathVariable("id") Integer id, Authentication authentication, Model model) {
        revisarPermiso(id, authentication);
        model.addAttribute("titulo", "Vista previa del reporte " + id);
        model.addAttribute("urlPdf", "/reporte/pdfreporte/" + id);
        model.addAttribute("urlDescargar", "/reporte/pdfreporte/" + id + "?descargar=true");
        model.addAttribute("urlRegresar", "/reporte/verreporte/" + id);
        return "pdf/vistaPrevia";
    }

    // El PDF de un reporte guardado
    @GetMapping("/pdfreporte/{id}")
    public ResponseEntity<byte[]> pdfGuardado(@PathVariable("id") Integer id,
                                              @RequestParam(value = "descargar", defaultValue = "false") boolean descargar,
                                              Authentication authentication) {
        Reporte reporte = revisarPermiso(id, authentication);
        return respuestaPdf(GeneradorPdf.generarReporte(reporte), "Reporte-" + id + ".pdf", descargar);
    }

    // metodos de apoyo

    // Datos del formulario de busqueda y la lista de reportes guardados
    private void llenarBuscador(Model model, Usuario yo, TipoReporte tipo, LocalDate desde, LocalDate hasta,
                                String evento, String categoria, String organizador) {
        model.addAttribute("tipos", TipoReporte.values());
        model.addAttribute("tipo", tipo);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("evento", evento);
        model.addAttribute("categoria", categoria);
        model.addAttribute("organizador", organizador);
        model.addAttribute("listaReporte", reporteService.buscarReportesDe(yo));
    }

    // Respuesta con el PDF. "inline" lo muestra en el navegador (vista previa) y "attachment" lo descarga
    private ResponseEntity<byte[]> respuestaPdf(byte[] pdf, String archivo, boolean descargar) {
        String modo = descargar ? "attachment" : "inline";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, modo + "; filename=\"" + archivo + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    // El administrador ve todos los reportes; el organizador solo los que el guardo
    private Reporte revisarPermiso(Integer id, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Reporte reporte = reporteService.buscarPorId(id);
        if (reporte == null || (!yo.esTipo(TipoUsuario.ADMINISTRADOR) && !reporte.getUsuario().getId().equals(yo.getId()))) {
            throw new AccessDeniedException("Ese reporte no es tuyo");
        }
        return reporte;
    }
}
