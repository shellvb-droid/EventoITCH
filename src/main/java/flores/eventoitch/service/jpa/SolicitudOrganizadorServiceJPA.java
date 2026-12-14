package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.EstadoSolicitud;
import flores.eventoitch.Model.SolicitudOrganizador;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.SolicitudOrganizadorRepository;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.ISolicitudOrganizadorService;
import flores.eventoitch.service.IUsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SolicitudOrganizadorServiceJPA implements ISolicitudOrganizadorService {

    @Autowired
    private SolicitudOrganizadorRepository repoSolicitud;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private INotificacionService notificacionService;

    @Override
    public List<SolicitudOrganizador> buscarTodas() {
        return repoSolicitud.findAll(Sort.by(Sort.Direction.DESC, "fechaSolicitud", "id"));
    }

    @Override
    public List<SolicitudOrganizador> buscarPendientes() {
        return repoSolicitud.findByEstadoOrderByFechaSolicitudAsc(EstadoSolicitud.PENDIENTE);
    }

    @Override
    public List<SolicitudOrganizador> buscarPorUsuario(Integer idUsuario) {
        return repoSolicitud.findByUsuarioIdOrderByFechaSolicitudDesc(idUsuario);
    }

    private SolicitudOrganizador buscarPorId(Integer id) {
        Optional<SolicitudOrganizador> optional = repoSolicitud.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public String solicitar(Usuario usuario, String motivo) {
        // 1) Solo estudiantes y docentes pueden pedir ser organizadores
        if (!usuario.esTipo(TipoUsuario.ESTUDIANTE) && !usuario.esTipo(TipoUsuario.DOCENTE)) {
            return "Solo los estudiantes y los docentes pueden solicitar ser organizadores";
        }
        // 2) Tiene que explicar que evento quiere organizar
        if (motivo == null || motivo.isBlank()) {
            return "Escribe qué evento quieres organizar y por qué";
        }
        // 3) Una sola solicitud pendiente a la vez
        if (!repoSolicitud.findByUsuarioIdAndEstado(usuario.getId(), EstadoSolicitud.PENDIENTE).isEmpty()) {
            return "Ya tienes una solicitud pendiente; espera a que el administrador la revise";
        }
        SolicitudOrganizador solicitud = new SolicitudOrganizador();
        solicitud.setUsuario(usuario);
        solicitud.setMotivo(motivo.trim());
        solicitud.setFechaSolicitud(LocalDateTime.now());
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        repoSolicitud.save(solicitud);

        notificacionService.enviarAAdministradores("Solicitud para ser organizador",
                usuario.getNombre() + " " + usuario.getApellidos() + " (" + usuario.getTipoUsuario().getNombre()
                        + ") quiere ser organizador: " + solicitud.getMotivo());
        System.out.println("Solicitud de organizador guardada: " + solicitud);
        return null;
    }

    @Override
    public String aceptar(Integer idSolicitud) {
        SolicitudOrganizador solicitud = buscarPorId(idSolicitud);
        if (solicitud == null || solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            return "La solicitud ya no esta pendiente";
        }
        solicitud.setEstado(EstadoSolicitud.ACEPTADA);
        solicitud.setFechaRespuesta(LocalDateTime.now());
        repoSolicitud.save(solicitud);

        // Cambia su tipo (y el rol de su cuenta) a organizador
        usuarioService.cambiarTipo(solicitud.getUsuario(), TipoUsuario.ORGANIZADOR);
        notificacionService.enviar(solicitud.getUsuario(), "Ya eres organizador",
                "El administrador aceptó tu solicitud. Cierra sesión y vuelve a entrar para ver las opciones de organizador.");
        return null;
    }

    @Override
    public String rechazar(Integer idSolicitud) {
        SolicitudOrganizador solicitud = buscarPorId(idSolicitud);
        if (solicitud == null || solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            return "La solicitud ya no esta pendiente";
        }
        solicitud.setEstado(EstadoSolicitud.RECHAZADA);
        solicitud.setFechaRespuesta(LocalDateTime.now());
        repoSolicitud.save(solicitud);
        notificacionService.enviar(solicitud.getUsuario(), "Solicitud para ser organizador rechazada",
                "El administrador rechazó tu solicitud para ser organizador. Puedes volver a enviarla.");
        return null;
    }
}
