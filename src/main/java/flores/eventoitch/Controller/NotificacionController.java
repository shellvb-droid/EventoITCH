package flores.eventoitch.Controller;

import flores.eventoitch.Model.Notificacion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedList;
import java.util.List;
import flores.eventoitch.util.Pagina;
import jakarta.servlet.http.HttpServletRequest;

// Controlador de Notificaciones (avisos dentro del sistema).
// Todas sus rutas empiezan con /notificacion
@Controller
@RequestMapping("/notificacion")
public class NotificacionController {

    @Autowired
    private INotificacionService notificacionService;

    @Autowired
    private IUsuarioService usuarioService;

    // listar
    // cada quien ve sus notificaciones; el administrador ve las de todos
    @GetMapping("/listarnotificacion")
    public String listar(@RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Authentication authentication, Model model) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (yo.esTipo(TipoUsuario.ADMINISTRADOR)) {
            mandarPagina(notificacionService.buscarTodas(), pagina, request, model);
        } else {
            mandarPagina(notificacionService.buscarPorUsuario(yo.getId()), pagina, request, model);
        }
        return "notificacion/listarNotificacion";
    }

    // marcar como leida
    // Si viene idUsuario, se regresa al panel de esa persona; si no, a la lista general
    @GetMapping("/marcarleida")
    public String marcarLeida(@RequestParam("id") Integer id,
                              @RequestParam(value = "idUsuario", required = false) Integer idUsuario,
                              Authentication authentication) {
        // Solo se marcan como leidas las notificaciones propias (ni el administrador marca las de otros)
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        Notificacion notificacion = notificacionService.buscarPorId(id);
        if (notificacion == null || !notificacion.getUsuario().getId().equals(yo.getId())) {
            throw new AccessDeniedException("Solo puedes marcar tus propias notificaciones");
        }
        notificacionService.marcarLeida(id);
        if (idUsuario != null) {
            return "redirect:/participante/panelparticipante/" + idUsuario;
        }
        return "redirect:/notificacion/listarnotificacion";
    }

    // Marca como leidas todas mis notificaciones
    @GetMapping("/marcartodasleidas")
    public String marcarTodasLeidas(Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        notificacionService.marcarTodasLeidas(yo.getId());
        return "redirect:/notificacion/listarnotificacion";
    }

    // busquedas

    @GetMapping("/buscarporparticipante")
    public String buscarPorParticipante(@RequestParam("nombre") String nombre,
                                        @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                                        Authentication authentication, Model model) {
        mandarPagina(soloLasMias(notificacionService.buscarPorNombreUsuario(nombre), authentication), pagina, request, model);
        model.addAttribute("busqueda", "participante contiene \"" + nombre + "\"");
        return "notificacion/listarNotificacion";
    }

    @GetMapping("/buscarportitulo")
    public String buscarPorTitulo(@RequestParam("titulo") String titulo,
                                  @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                                  Authentication authentication, Model model) {
        mandarPagina(soloLasMias(notificacionService.buscarPorTitulo(titulo), authentication), pagina, request, model);
        model.addAttribute("busqueda", "titulo contiene \"" + titulo + "\"");
        return "notificacion/listarNotificacion";
    }

    // Manda a la vista solo las 25 notificaciones de la pagina que se esta viendo
    private void mandarPagina(List<Notificacion> lista, int pagina, HttpServletRequest request, Model model) {
        Pagina<Notificacion> paginaActual = Pagina.de(lista, pagina, request);
        model.addAttribute("listaNotificacion", paginaActual.getElementos());
        model.addAttribute("pagina", paginaActual);
    }

    // En las busquedas: el administrador ve todas; los demas, solo las suyas
    private List<Notificacion> soloLasMias(List<Notificacion> lista, Authentication authentication) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (yo.esTipo(TipoUsuario.ADMINISTRADOR)) {
            return lista;
        }
        List<Notificacion> mias = new LinkedList<Notificacion>();
        for (Notificacion notificacion : lista) {
            if (notificacion.getUsuario().getId().equals(yo.getId())) {
                mias.add(notificacion);
            }
        }
        return mias;
    }
}
