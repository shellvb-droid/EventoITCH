package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Al extender JpaRepository ya tengo save, findById, findAll y deleteById sin escribirlos.
// Los demas metodos son "derivados": Spring arma el SQL leyendo el nombre del metodo
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    // Con estatus 1 me da la lista de categorias activas
    List<Categoria> findByEstatus(Integer estatus);

    // Lo uso para no repetir nombres y para reactivar una categoria eliminada
    Categoria findByNombre(String nombre);

    // busquedas

    // Busqueda por ID (solo si esta activa)
    Categoria findByIdAndEstatus(Integer id, Integer estatus);

    // Busqueda por nombre, solo de las categorias activas
    // "Containing" hace que Spring genere el like de MySQL y le ponga los % solo
    List<Categoria> findByNombreContainingAndEstatus(String nombre, Integer estatus);
}
