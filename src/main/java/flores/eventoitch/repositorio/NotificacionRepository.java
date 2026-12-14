package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

    // Avisos de un usuario, los mas nuevos primero
    List<Notificacion> findByUsuarioIdOrderByFechaEnvioDescIdDesc(Integer idUsuario);

    // Avisos de un usuario leidos o sin leer (leido = false -> los nuevos)
    List<Notificacion> findByUsuarioIdAndLeido(Integer idUsuario, Boolean leido);

    // Cuantos avisos sin leer tiene un usuario
    long countByUsuarioIdAndLeido(Integer idUsuario, Boolean leido);

    // Cuantos avisos sin leer hay en total (para el contador del menu)
    long countByLeido(Boolean leido);

    // busquedas

    // Por nombre del usuario, los mas nuevos primero
    List<Notificacion> findByUsuarioNombreContainingOrderByFechaEnvioDescIdDesc(String nombre);

    // Por titulo del aviso (por ejemplo "cupo", "cancelado", "recordatorio")
    List<Notificacion> findByTituloContainingOrderByFechaEnvioDescIdDesc(String titulo);
}
