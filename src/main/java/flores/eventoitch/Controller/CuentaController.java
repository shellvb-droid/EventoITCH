package flores.eventoitch.Controller;

import flores.eventoitch.Model.Autenticacion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// datos de la cuenta del usuario que inicio sesion y cambio de contrasena
@Controller
@RequestMapping("/cuenta")
public class CuentaController {

    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/micuenta")
    public String mostrarCuenta(Authentication authentication, Model model) {
        Usuario usuario = usuarioService.buscarPorUsername(authentication.getName());
        model.addAttribute("usuario", usuario);
        model.addAttribute("cuenta", usuarioService.buscarAutenticacion(usuario.getId()));
        return "usuario/miCuenta";
    }

    @PostMapping("/cambiarclave")
    public String cambiarClave(@RequestParam("actual") String actual, @RequestParam("nueva") String nueva,
                               @RequestParam("confirmar") String confirmar, Authentication authentication,
                               RedirectAttributes attributes) {
        Usuario usuario = usuarioService.buscarPorUsername(authentication.getName());
        Autenticacion cuenta = usuarioService.buscarAutenticacion(usuario.getId());
        // matches compara la clave escrita con la cifrada que esta en la base de datos
        if (!passwordEncoder.matches(actual, cuenta.getPasswordHash())) {
            attributes.addFlashAttribute("error", "La contrasena actual no es correcta");
        } else if (nueva == null || nueva.length() < 6) {
            attributes.addFlashAttribute("error", "La contrasena nueva debe tener al menos 6 caracteres");
        } else if (!nueva.equals(confirmar)) {
            attributes.addFlashAttribute("error", "Las contrasenas nuevas no coinciden");
        } else {
            usuarioService.cambiarPassword(usuario, nueva);
            attributes.addFlashAttribute("msg", "Contrasena actualizada");
        }
        return "redirect:/cuenta/micuenta";
    }
}
