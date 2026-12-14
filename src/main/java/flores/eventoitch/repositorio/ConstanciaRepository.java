package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Constancia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConstanciaRepository extends JpaRepository<Constancia, Integer> {

    // Constancia de una persona en un evento (o null): para no generarla dos veces
    Constancia findByEstudianteIdAndEventoId(Integer idEstudiante, Integer idEvento);

    // Constancias de una persona (para su panel)
    List<Constancia> findByEstudianteIdOrderByFechaEmisionDesc(Integer idEstudiante);

    // Constancias de un evento
    List<Constancia> findByEventoIdOrderByFolioUnicoAsc(Integer idEvento);

    // Cuantas constancias tiene un evento (para los reportes)
    long countByEventoId(Integer idEvento);

    // busquedas

    // Por folio: los folios que contienen el texto
    List<Constancia> findByFolioUnicoContaining(String folio);

    // Por nombre del participante
    List<Constancia> findByEstudianteNombreContaining(String nombre);

    // Por nombre del evento
    List<Constancia> findByEventoTituloContaining(String titulo);
}
