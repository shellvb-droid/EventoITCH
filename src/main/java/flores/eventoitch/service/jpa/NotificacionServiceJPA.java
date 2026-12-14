package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Notificacion;
import flores.eventoitch.Model.TipoNotificacion;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.NotificacionRepository;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NotificacionServiceJPA implements INotificacionService {

    @Autowired
    private NotificacionRepository repoNotificacion;

    // Para saber quienes son los administradores
    @Autowired
    private IUsuarioService usuarioService;

    @Override
    public void enviar(Usuario usuario, String titulo, String mensaje) {
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuario(usuario);
        notificacion.setTitulo(titulo);
        notificacion.setMensaje(mensaje);
        notificacion.setTipo(TipoNotificacion.SISTEMA);
        notificacion.setFechaEnvio(LocalDateTime.now());
        notificacion.setLeido(false);
        repoNotificacion.save(notificacion);
        System.out.println("Notificacion enviada: " + notificacion);
    }

    @Override
    public void enviarAAdministradores(String titulo, String mensaje) {
        for (Usuario administrador : usuarioService.buscarActivosPorTipo(TipoUsuario.ADMINISTRADOR)) {
            enviar(administrador, titulo, mensaje);
        }
    }

    @Override
    public List<Notificacion> buscarTodas() {
        // Ordenadas por fecha de envio y id, de la mas nueva a la mas vieja
        return repoNotificacion.findAll(Sort.by(Sort.Direction.DESC, "fechaEnvio", "id"));
    }

    @Override
    public Notificacion buscarPorId(Integer id) {
        Optional<Notificacion> optional = repoNotificacion.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public List<Notificacion> buscarPorUsuario(Integer idUsuario) {
        return repoNotificacion.findByUsuarioIdOrderByFechaEnvioDescIdDesc(idUsuario);
    }

    @Override
    public long contarSinLeer(Integer idUsuario) {
        return repoNotificacion.countByUsuarioIdAndLeido(idUsuario, false);
    }

    @Override
    public void marcarLeida(Integer id) {
        Notificacion notificacion = buscarPorId(id);
        if (notificacion != null) {
            notificacion.setLeido(true);
            repoNotificacion.save(notificacion);
        }
    }

    @Override
    public void marcarTodasLeidas(Integer idUsuario) {
        List<Notificacion> sinLeer = repoNotificacion.findByUsuarioIdAndLeido(idUsuario, false);
        for (Notificacion notificacion : sinLeer) {
            notificacion.setLeido(true);
        }
        // saveAll guarda toda la lista de una vez
        repoNotificacion.saveAll(sinLeer);
    }

    @Override
    public List<Notificacion> buscarPorNombreUsuario(String nombre) {
        return repoNotificacion.findByUsuarioNombreContainingOrderByFechaEnvioDescIdDesc(nombre.trim());
    }

    @Override
    public List<Notificacion> buscarPorTitulo(String titulo) {
        return repoNotificacion.findByTituloContainingOrderByFechaEnvioDescIdDesc(titulo.trim());
    }
}
