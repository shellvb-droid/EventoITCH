package flores.eventoitch.repositorio;

import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Inscripcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Integer> {

    // Inscripciones de un evento en cierto estado, en orden de llegada.
    // Si dos se inscribieron en el mismo segundo, gana el id mas chico (se guardo primero)
    // (OrderByFechaInscripcionAscIdAsc: primero por fecha de inscripcion y despues por id)
    // Con estado EN_LISTA_ESPERA sale la lista de espera ya ordenada: el primero es la posicion 1
    List<Inscripcion> findByEventoIdAndEstadoOrderByFechaInscripcionAscIdAsc(Integer idEvento, EstadoInscripcion estado);

    // Cuantos hay en cierto estado: countBy cuenta las inscripciones del evento con ese estado
    // (con INSCRITO dice cuantos lugares del cupo ya estan ocupados)
    long countByEventoIdAndEstado(Integer idEvento, EstadoInscripcion estado);

    // Todas las inscripciones de un evento (cualquier estado), en orden de llegada
    List<Inscripcion> findByEventoIdOrderByFechaInscripcionAscIdAsc(Integer idEvento);

    // La inscripcion de una persona a un evento (o null si nunca se ha inscrito)
    Inscripcion findByEventoIdAndEstudianteId(Integer idEvento, Integer idEstudiante);

    // La inscripcion de un evento por el numero de control de la persona (o null)
    // ("EstudianteNumeroControl" entra a la persona de la inscripcion y revisa su numero de control)
    // (registro rapido de asistencia: se escribe el numero de control y se da Enter)
    Inscripcion findByEventoIdAndEstudianteNumeroControl(Integer idEvento, String numeroControl);

    // Inscripciones de una persona, las mas nuevas primero (para su panel)
    List<Inscripcion> findByEstudianteIdOrderByFechaInscripcionDesc(Integer idEstudiante);

    // Inscripciones de una persona que estan en alguno de los estados de la lista.
    // "In" revisa que el estado sea alguno de la lista, por ejemplo INSCRITO o EN_LISTA_ESPERA
    // (para revisar que no se inscriba a dos eventos a la misma hora)
    List<Inscripcion> findByEstudianteIdAndEstadoIn(Integer idEstudiante, List<EstadoInscripcion> estados);

    // Todas las inscripciones en cierto estado, en orden de llegada
    // (con SOLICITADA: las solicitudes que faltan por revisar)
    List<Inscripcion> findByEstadoOrderByFechaInscripcionAscIdAsc(EstadoInscripcion estado);

    // busquedas

    // Por nombre del evento: "EventoTitulo" entra al evento y revisa que su titulo contenga el texto
    List<Inscripcion> findByEventoTituloContainingOrderByFechaInscripcionAsc(String titulo);

    // Por nombre del participante: "EstudianteNombre" entra a la persona y revisa que su nombre contenga el texto
    List<Inscripcion> findByEstudianteNombreContainingOrderByFechaInscripcionAsc(String nombre);
}
