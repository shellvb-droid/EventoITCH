package flores.eventoitch.service;

import flores.eventoitch.Model.Notificacion;
import flores.eventoitch.Model.Usuario;

import java.util.List;

// Avisos dentro del sistema; lo implementa NotificacionServiceJPA
public interface INotificacionService {

    // Crea y guarda un aviso nuevo (tipo SISTEMA, sin leer, con la fecha y hora de ahora)
    void enviar(Usuario usuario, String titulo, String mensaje);

    // El mismo aviso para todos los administradores activos
    void enviarAAdministradores(String titulo, String mensaje);

    // Todos los avisos, los mas nuevos primero
    List<Notificacion> buscarTodas();

    Notificacion buscarPorId(Integer id);

    // Avisos de un usuario, los mas nuevos primero
    List<Notificacion> buscarPorUsuario(Integer idUsuario);

    // Cuantos avisos sin leer tiene un usuario
    long contarSinLeer(Integer idUsuario);

    void marcarLeida(Integer id);

    void marcarTodasLeidas(Integer idUsuario);

    // ---- Busquedas ----
    List<Notificacion> buscarPorNombreUsuario(String nombre);

    List<Notificacion> buscarPorTitulo(String titulo);
}
