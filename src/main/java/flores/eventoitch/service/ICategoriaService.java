package flores.eventoitch.service;

import flores.eventoitch.Model.Categoria;

import java.util.List;

// Aqui solo se declara que se puede hacer con las categorias.
// El como lo hace CategoriaServiceJPA; el controlador solo conoce esta interfaz
public interface ICategoriaService {

    // Todas las categorias activas
    List<Categoria> buscarTodasCategoria();

    // Busca por id sin importar el estatus (uso interno)
    Categoria buscarCategoriaPorId(Integer id);

    // Busca por id solo si esta activa (para la barra de busqueda y para editar)
    Categoria buscarCategoriaActivaPorId(Integer id);

    // Busqueda con like por nombre (solo activas)
    List<Categoria> buscarCategoriasPorNombre(String nombre);

    // Regresa false si ya existe una categoria activa con ese nombre.
    // Si existia pero estaba eliminada, la reactiva
    boolean guardarCategoria(Categoria categoria);

    // Actualiza una categoria que se esta editando.
    // Regresa false si el nombre nuevo ya lo tiene otra categoria
    boolean actualizarCategoria(Categoria categoria);

    // Borrado logico: estatus = 0.
    // Regresa false si la categoria la usa algun evento (no se elimina)
    boolean eliminarCategoria(Integer id);
}
