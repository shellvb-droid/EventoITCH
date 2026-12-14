package flores.eventoitch.Controller;

import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// @ControllerAdvice se aplica a todos los controladores; el metodo de abajo
// se ejecuta antes de mostrar cualquier pagina, asi no hay que repetirlo en cada controlador
@ControllerAdvice
public class UsuarioSesionAdvice {

    @Autowired
    private IUsuarioService usuarioService;

    // Deja en el Model al usuario que inicio sesion ("usuarioSesion") para que el menu
    // (fragments/menu.html) muestre su foto, nombre y tipo; sin sesion queda en null.
    // Tambien guarda la fecha y hora de su ultimo acceso al sistema
    @ModelAttribute("usuarioSesion")
    public Usuario usuarioSesion(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        Usuario usuario = usuarioService.buscarPorUsername(authentication.getName());
        if (usuario != null) {
            usuarioService.registrarAcceso(usuario);
        }
        return usuario;
    }
}
