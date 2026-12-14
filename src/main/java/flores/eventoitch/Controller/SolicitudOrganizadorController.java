package flores.eventoitch.Controller;

import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.ISolicitudOrganizadorService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Solicitudes para ser organizador.
//  - El estudiante o el docente la manda (/solicitar y /guardar)
//  - El administrador la acepta o la rechaza (/listar, /aceptar y /rechazar)
// Todas sus rutas empiezan con /solicitudorganizador
@Controller
@RequestMapping("/solicitudorganizador")
public class SolicitudOrganizadorController {

    @Autowired
    private ISolicitudOrganizadorService solicitudService;

    @Autowired
    private IUsuarioService usuarioService;

    // estudiante o docente

    // Formulario para pedir ser organizador, y abajo sus solicitudes anteriores
    @GetMapping("/solicitar")
    public String mostrarFormulario(Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        model.addAttribute("misSolicitudes", solicitudService.buscarPorUsuario(yo.getId()));
        return "solicitudorganizador/formSolicitud";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam("motivo") String motivo, Authentication authentication,
                          RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        String error = solicitudService.solicitar(yo, motivo);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Tu solicitud se envió al administrador. Te llegará una notificación con su respuesta.");
        }
        return "redirect:/solicitudorganizador/solicitar";
    }

    // administrador

    @GetMapping("/listar")
    public String listar(Model model) {
        model.addAttribute("pendientes", solicitudService.buscarPendientes());
        model.addAttribute("todas", solicitudService.buscarTodas());
        return "solicitudorganizador/listarSolicitud";
    }

    @GetMapping("/aceptar")
    public String aceptar(@RequestParam("id") Integer id, RedirectAttributes attributes) {
        String error = solicitudService.aceptar(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Solicitud aceptada: el usuario ahora es ORGANIZADOR");
        }
        return "redirect:/solicitudorganizador/listar";
    }

    @GetMapping("/rechazar")
    public String rechazar(@RequestParam("id") Integer id, RedirectAttributes attributes) {
        String error = solicitudService.rechazar(id);
        if (error != null) {
            attributes.addFlashAttribute("error", error);
        } else {
            attributes.addFlashAttribute("msg", "Solicitud rechazada");
        }
        return "redirect:/solicitudorganizador/listar";
    }
}
