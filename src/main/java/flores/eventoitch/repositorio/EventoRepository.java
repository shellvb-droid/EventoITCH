package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Integer> {

    // busquedas
    // (la busqueda por ID usa findById, que ya viene en JpaRepository)

    // busqueda por nombre
    // Los eventos cuyo titulo contiene el texto
    List<Evento> findByTituloContaining(String titulo);

    // busqueda por lugar
    // "EspacioNombre" = entra al atributo espacio y de ahi a su nombre (evento.espacio.nombre)
    List<Evento> findByEspacioNombreContaining(String nombreEspacio);

    // metodos de apoyo

    // Eventos de una categoria (por el id de la categoria)
    // (para no eliminar una categoria que todavia usa algun evento)
    List<Evento> findByCategoriaId(Integer idCategoria);

    // Eventos de un organizador (por el id del organizador)
    // (el organizador solo ve y maneja sus eventos)
    List<Evento> findByOrganizadorId(Integer idOrganizador);

    // Eventos de un espacio (por el id del espacio)
    // (para no eliminar un espacio en uso y para revisar su capacidad al editarlo)
    List<Evento> findByEspacioId(Integer idEspacio);
}
