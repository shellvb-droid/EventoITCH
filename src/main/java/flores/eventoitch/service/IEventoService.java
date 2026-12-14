package flores.eventoitch.service;

import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Usuario;

import java.util.List;

// Lo que se puede hacer con los eventos; lo implementa EventoServiceJPA
public interface IEventoService {

    List<Evento> buscarTodosEventos();

    // Los eventos que puede administrar un usuario:
    // el administrador todos y el organizador solo los suyos
    List<Evento> buscarEventosQuePuedeAdministrar(Usuario usuario);

    // true si el usuario puede administrar el evento (es el administrador o es su organizador)
    boolean puedeAdministrar(Evento evento, Usuario usuario);

    // Busqueda por ID (tambien se usa para editar y ver detalle)
    Evento buscarEventoPorId(Integer id);

    // Busqueda por nombre (titulo) con like
    List<Evento> buscarEventosPorTitulo(String titulo);

    // Busqueda por lugar (nombre del espacio) con like
    List<Evento> buscarEventosPorLugar(String nombreEspacio);

    // Guarda (nuevo o editado).
    // Regresa null si todo salio bien, o un texto con el error si algo no cumple
    String guardarEvento(Evento evento);

    // Guarda los cambios de un evento sin volver a validar (por ejemplo, cuando cambia su estado
    // por el clima o cuando la agenda le cambia el espacio)
    void actualizar(Evento evento);

    // Borrado real: los eventos no llevan estatus activo/inactivo,
    // asi que si se borran de la base de datos
    void eliminarEvento(Integer id);
}
