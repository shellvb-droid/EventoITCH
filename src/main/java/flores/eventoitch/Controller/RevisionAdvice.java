package flores.eventoitch.Controller;

import java.time.LocalDateTime;

import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IClimaService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// @ControllerAdvice se aplica a todos los controladores: el metodo de abajo se ejecuta
// antes de mostrar cualquier pagina, asi no hay que repetirlo en cada controlador
@ControllerAdvice
public class RevisionAdvice {

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private INotificacionService notificacionService;

    @Autowired
    private IClimaService climaService;

    @Autowired
    private IUsuarioService usuarioService;

    // 1) Revisa los eventos: los que ya empezaron dejan SIN_CUPO a su lista de espera
    //    y los que empiezan en menos de 24 horas mandan su recordatorio.
    // 2) Una vez al dia revisa el clima de los eventos al aire libre (microservicio de clima).
    // 3) Deja en el Model cuantos avisos sin leer tiene el usuario que inicio sesion
    //    ("notificacionesSinLeer") para que el menu (fragments/menu.html) lo muestre junto a Notificaciones
    // Ultima vez que se revisaron los eventos. Antes se revisaban en cada pagina que se abria;
    // ahora como maximo una vez por minuto (los cambios de estado son por minuto, asi que no se pierde nada)
    private volatile LocalDateTime ultimaRevision;

    @ModelAttribute("notificacionesSinLeer")
    public long revisarEventos(Authentication authentication) {
        LocalDateTime ahora = LocalDateTime.now();
        if (ultimaRevision == null || !ahora.isBefore(ultimaRevision.plusMinutes(1))) {
            ultimaRevision = ahora;
            inscripcionService.revisarEventos();
        }
        climaService.revisarClimaDelDia();
        if (authentication == null) {
            return 0;
        }
        Usuario usuario = usuarioService.buscarPorUsername(authentication.getName());
        return usuario == null ? 0 : notificacionService.contarSinLeer(usuario.getId());
    }
}
