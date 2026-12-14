package flores.eventoitch.service;

import flores.eventoitch.Model.Espacio;

import java.util.List;

// Lo que se puede hacer con los espacios; lo implementa EspacioServiceJPA
public interface IEspacioService {

    // Todos los espacios activos
    List<Espacio> buscarTodosEspacios();

    // Activos y disponibles (son los que se ofrecen al registrar un evento)
    List<Espacio> buscarEspaciosDisponibles();

    // Busca por id sin importar el estatus (uso interno)
    Espacio buscarEspacioPorId(Integer id);

    // Busca por id solo si esta activo
    Espacio buscarEspacioActivoPorId(Integer id);

    // Busqueda con like por nombre
    List<Espacio> buscarEspaciosPorNombre(String nombre);

    // Nuevo. Regresa null si todo bien, o el texto del error
    // (por ejemplo, si ya existe un espacio activo con ese nombre)
    String guardarEspacio(Espacio espacio);

    // Editar. Regresa null si todo bien, o el texto del error
    // (nombre repetido, o capacidad menor que el cupo de algun evento)
    String actualizarEspacio(Espacio espacio);

    // Borrado logico: estatus = 0 y la foto regresa a noImagen.jpg
    // (el archivo de la foto lo borra del disco el controlador).
    // Regresa false si el espacio lo usa algun evento (no se elimina)
    boolean eliminarEspacio(Integer id);
}
