package flores.eventoitch.Controller;

import flores.eventoitch.Model.Autenticacion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import flores.eventoitch.util.Pagina;
import jakarta.servlet.http.HttpServletRequest;

// crud de usuarios. Solo el administrador entra aqui (DatabaseWebSecurity).
// Aqui tambien se cambia el tipo (rol) de un usuario: por ejemplo, un estudiante que va a organizar un evento.
// Todas sus rutas empiezan con /usuario
@Controller
@RequestMapping("/usuario")
public class UsuarioController {

    @Autowired
    private IUsuarioService usuarioService;

    // Carpeta de imagenes (application.properties); las fotos de perfil van ahi
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // listar
    @GetMapping("/listarusuario")
    public String listar(@RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Model model) {
        mandarPagina(usuarioService.buscarTodos(), pagina, request, model);
        return "usuario/listarUsuario";
    }

    // Buscador: nombre, apellidos o numero de control / RFC (como el de Participantes)
    // URL: /usuario/buscarusuario?texto=ana
    @GetMapping("/buscarusuario")
    public String buscar(@RequestParam("texto") String texto,
                         @RequestParam(value = "pagina", defaultValue = "0") int pagina, HttpServletRequest request,
                         Model model) {
        mandarPagina(usuarioService.buscarUsuarios(texto), pagina, request, model);
        model.addAttribute("busqueda", "nombre, apellidos o numero de control contiene \"" + texto + "\"");
        return "usuario/listarUsuario";
    }

    // crear
    @GetMapping("/crearusuario")
    public String mostrarFormularioCrear(Model model) {
        Usuario usuario = new Usuario();
        // objeto vacio para que th:field pueda llenar tipoUsuario.id (igual que categoria.id en Eventos)
        usuario.setTipoUsuario(new TipoUsuario());
        model.addAttribute("usuario", usuario);
        model.addAttribute("tipos", usuarioService.buscarTiposUsuario());
        return "usuario/formUsuario";
    }

    // Recibe el formulario de crear y de editar (es el mismo formulario).
    // "password" va aparte porque no es un atributo de Usuario (se guarda cifrada en Autenticacion)
    @PostMapping("/guardarusuario")
    public String guardar(Usuario usuario, Model model, Authentication authentication,
                          @RequestParam(value = "password", required = false) String password,
                          @RequestParam(value = "archivoImagen", required = false) MultipartFile multiPart,
                          RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        // El administrador no puede quitarse a si mismo el tipo administrador (se quedaria sin acceso)
        if (usuario.getId() != null && usuario.getId().equals(yo.getId()) && usuario.getTipoUsuario() != null
                && !yo.getTipoUsuario().getId().equals(usuario.getTipoUsuario().getId())) {
            model.addAttribute("error", "No puedes cambiar tu propio tipo de usuario");
            model.addAttribute("tipos", usuarioService.buscarTiposUsuario());
            return "usuario/formUsuario";
        }

        // Foto que tenia antes de editar; se borra despues, solo si se guardo sin errores
        String fotoAnterior = null;
        if (usuario.getId() != null) {
            Usuario original = usuarioService.buscarUsuarioPorId(usuario.getId());
            if (original != null) {
                fotoAnterior = original.getFotografia();
            }
        }
        // foto nueva (si subieron una); si no, se queda la que tenia
        usuario.setFotografia(null);
        if (multiPart != null && !multiPart.isEmpty()) {
            usuario.setFotografia(Utileria.guardarArchivo(multiPart, rutaImagenes));
        }

        String error = usuarioService.guardarUsuario(usuario, password);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("tipos", usuarioService.buscarTiposUsuario());
            return "usuario/formUsuario";
        }
        if (usuario.getFotografia() != null && fotoAnterior != null) {
            Utileria.eliminarArchivo(fotoAnterior, rutaImagenes);
        }
        attributes.addFlashAttribute("msg", "Usuario guardado correctamente");
        return "redirect:/usuario/listarusuario";
    }

    // editar (y cambiar rol)
    @GetMapping("/editarusuario/{id}")
    public String mostrarFormularioEditar(@PathVariable("id") Integer id, Model model) {
        Usuario usuario = usuarioService.buscarUsuarioPorId(id);
        if (usuario == null) {
            return "redirect:/usuario/listarusuario";
        }
        model.addAttribute("usuario", usuario);
        model.addAttribute("tipos", usuarioService.buscarTiposUsuario());
        model.addAttribute("cuenta", usuarioService.buscarAutenticacion(id));
        // se reutiliza el mismo formulario de alta, ya con los datos cargados
        return "usuario/formUsuario";
    }

    // eliminar (borrado logico)
    // No se borra de la BD: estatus 0. Ya no puede iniciar sesion ni aparece en las listas.
    // Si despues se registra otra vez con el mismo numero de control, se reactiva
    @GetMapping("/eliminarusuario")
    public String eliminar(@RequestParam("id") Integer id, Authentication authentication,
                           RedirectAttributes attributes) {
        Usuario yo = usuarioService.buscarPorUsername(authentication.getName());
        if (yo.getId().equals(id)) {
            attributes.addFlashAttribute("error", "No puedes darte de baja a ti mismo");
            return "redirect:/usuario/listarusuario";
        }
        usuarioService.eliminarUsuario(id);
        attributes.addFlashAttribute("msg", "Usuario dado de baja (ya no puede iniciar sesión)");
        return "redirect:/usuario/listarusuario";
    }

    @GetMapping("/activarusuario")
    public String activar(@RequestParam("id") Integer id, RedirectAttributes attributes) {
        usuarioService.activarUsuario(id);
        attributes.addFlashAttribute("msg", "Usuario activado");
        return "redirect:/usuario/listarusuario";
    }

    // id del usuario -> su cuenta de acceso (para mostrar el username y su ultimo acceso)
    // Manda a la vista solo los 25 usuarios de la pagina; sus cuentas se buscan solo para ellos
    private void mandarPagina(List<Usuario> lista, int pagina, HttpServletRequest request, Model model) {
        Pagina<Usuario> paginaActual = Pagina.de(lista, pagina, request);
        model.addAttribute("listaUsuario", paginaActual.getElementos());
        model.addAttribute("pagina", paginaActual);
        model.addAttribute("cuentas", buscarCuentas(paginaActual.getElementos()));
    }

    private Map<Integer, Autenticacion> buscarCuentas(List<Usuario> lista) {
        Map<Integer, Autenticacion> cuentas = new HashMap<Integer, Autenticacion>();
        for (Usuario usuario : lista) {
            cuentas.put(usuario.getId(), usuarioService.buscarAutenticacion(usuario.getId()));
        }
        return cuentas;
    }
}
