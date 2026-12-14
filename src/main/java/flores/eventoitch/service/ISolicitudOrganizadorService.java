package flores.eventoitch.service;

import flores.eventoitch.Model.SolicitudOrganizador;
import flores.eventoitch.Model.Usuario;

import java.util.List;

// Solicitudes de estudiantes y docentes para ser organizador; lo implementa SolicitudOrganizadorServiceJPA
public interface ISolicitudOrganizadorService {

    // Todas, las mas nuevas primero
    List<SolicitudOrganizador> buscarTodas();

    // Las que faltan por revisar, las mas viejas primero
    List<SolicitudOrganizador> buscarPendientes();

    // Las de un usuario, las mas nuevas primero
    List<SolicitudOrganizador> buscarPorUsuario(Integer idUsuario);

    // El usuario manda su solicitud. Regresa null si todo bien o el texto del error
    String solicitar(Usuario usuario, String motivo);

    // El administrador la acepta: el usuario pasa a ser organizador. Regresa null o el error
    String aceptar(Integer idSolicitud);

    // El administrador la rechaza. Regresa null o el error
    String rechazar(Integer idSolicitud);
}
