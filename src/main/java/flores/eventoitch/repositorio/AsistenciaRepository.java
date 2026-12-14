package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Integer> {

    // Asistencias de una inscripcion (una por cada dia que fue)
    List<Asistencia> findByInscripcionIdOrderByFechaHoraEntradaAsc(Integer idInscripcion);

    // Cuantos dias ha asistido: countBy cuenta los registros de esa inscripcion con ese valor de asistio
    // (con asistio = true; si el administrador cambio un registro a "no asistio", ese ya no cuenta)
    long countByInscripcionIdAndAsistio(Integer idInscripcion, Boolean asistio);

    // Historial de asistencias de una persona, las mas nuevas primero
    List<Asistencia> findByEstudianteIdOrderByFechaHoraEntradaDesc(Integer idEstudiante);

    // Asistencia de una inscripcion en un dia: "Between" busca la fechaHoraEntrada entre las 00:00 y las 23:59:59 del dia
    // Sirve para no registrar dos veces el mismo dia
    List<Asistencia> findByInscripcionIdAndFechaHoraEntradaBetween(Integer idInscripcion,
                                                                  LocalDateTime desde, LocalDateTime hasta);

    // Todas las asistencias de un evento, en el orden en que fueron llegando
    List<Asistencia> findByEventoIdOrderByFechaHoraEntradaAsc(Integer idEvento);

    // reportes: asistencias de un evento entre dos fechas (con asistio = true, las que si cuentan)
    List<Asistencia> findByEventoIdAndAsistioAndFechaHoraEntradaBetween(Integer idEvento, Boolean asistio,
                                                                       LocalDateTime desde, LocalDateTime hasta);

    // busquedas

    // Por nombre del evento
    List<Asistencia> findByEventoTituloContainingOrderByFechaHoraEntradaDesc(String titulo);

    // Por nombre del participante
    List<Asistencia> findByEstudianteNombreContainingOrderByFechaHoraEntradaDesc(String nombre);
}
