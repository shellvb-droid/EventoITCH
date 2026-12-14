package flores.eventoitch.repositorio;

import flores.eventoitch.Model.EstadoSolicitud;
import flores.eventoitch.Model.SolicitudOrganizador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitudOrganizadorRepository extends JpaRepository<SolicitudOrganizador, Integer> {

    // Solicitudes en cierto estado, las mas viejas primero (con PENDIENTE: las que faltan por revisar)
    List<SolicitudOrganizador> findByEstadoOrderByFechaSolicitudAsc(EstadoSolicitud estado);

    // Todas las solicitudes de un usuario, las mas nuevas primero
    List<SolicitudOrganizador> findByUsuarioIdOrderByFechaSolicitudDesc(Integer idUsuario);

    // Solicitudes de un usuario en cierto estado (para no dejarlo mandar dos pendientes a la vez)
    List<SolicitudOrganizador> findByUsuarioIdAndEstado(Integer idUsuario, EstadoSolicitud estado);
}
