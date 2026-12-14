package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.EstadoDisponibilidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaRepository extends JpaRepository<Agenda, Integer> {

    // busquedas de la agenda

    // 1) y 2) Fecha especifica y rango de fechas.
    //    Un evento aparece si alguno de sus dias cae en lo que se busco:
    //    Condicion: la fecha de inicio es menor o igual a la primera fecha y la de fin mayor o igual a la segunda
    //    - Fecha especifica: se manda la misma fecha en los dos parametros
    //      (buscar el 11 de diciembre encuentra el evento del 10 al 13)
    //    - Rango: se manda (hasta, desde), asi salen los eventos que se enciman con el rango
    List<Agenda> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(LocalDate fecha1, LocalDate fecha2);

    // 3) Hora: horarios que estan ocurriendo a esa hora
    //    Condicion: ya empezo (horaInicio menor o igual) y todavia no termina (horaFin mayor)
    //    (se le manda la misma hora en los dos parametros)
    List<Agenda> findByHoraInicioLessThanEqualAndHoraFinGreaterThan(LocalTime hora1, LocalTime hora2);

    // 4) Rango de horas: horarios que empiezan entre dos horas
    //    "Between": la hora de inicio esta entre las dos horas
    List<Agenda> findByHoraInicioBetween(LocalTime desde, LocalTime hasta);

    // 5) Nombre del evento: "EventoTitulo" entra al evento del horario y revisa que su titulo contenga el texto
    List<Agenda> findByEventoTituloContaining(String titulo);

    // 6) Espacio: "EspacioNombre" entra al espacio del horario y revisa que su nombre contenga el texto
    List<Agenda> findByEspacioNombreContaining(String nombre);

    // metodos de apoyo

    // Pagina de inicio: horarios que terminan hoy o despues, del mas proximo al mas lejano
    // Condicion: la fecha de fin es hoy o despues; se ordenan por fecha y hora de inicio
    List<Agenda> findByFechaFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(LocalDate fecha);

    // El horario de un evento (para su detalle, inscripciones, QR y constancias).
    // Es una lista porque los registros viejos pueden tener mas de uno
    List<Agenda> findByEventoId(Integer idEvento);

    // reportes
    // Horarios con algun dia entre dos fechas (se manda hasta, desde, igual que en la busqueda por rango)
    // y que ademas cumplen los filtros: el titulo del evento, el nombre de su categoria y el nombre
    // de su organizador deben contener el texto que se escribio.
    // Si un filtro se deja vacio se manda "" y no filtra nada, porque cualquier texto contiene ""

    // Administrador: de todos los organizadores
    List<Agenda> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEventoTituloContainingAndEventoCategoriaNombreContainingAndEventoOrganizadorNombreContainingOrderByFechaInicioAsc(
            LocalDate hasta, LocalDate desde, String titulo, String categoria, String organizador);

    // Organizador: solo los eventos que el organiza (por el id del organizador)
    List<Agenda> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEventoTituloContainingAndEventoCategoriaNombreContainingAndEventoOrganizadorIdOrderByFechaInicioAsc(
            LocalDate hasta, LocalDate desde, String titulo, String categoria, Integer idOrganizador);

    // traslape
    // Busca horarios ocupados del mismo espacio que choquen con el horario nuevo.
    // Chocan si los dias se enciman Y las horas tambien:
    // - mismo espacio y con el estado de disponibilidad que se manda (OCUPADO)
    // - fechaInicio menor o igual a la fecha de fin nueva y fechaFin mayor o igual a la fecha de inicio nueva
    // - horaInicio menor que la hora de fin nueva y horaFin mayor que la hora de inicio nueva
    // (de 10 a 12 y de 12 a 14 no chocan, porque uno termina justo cuando empieza el otro)
    List<Agenda> findByEspacioIdAndEstadoDisponibilidadAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndHoraInicioLessThanAndHoraFinGreaterThan(
            Integer idEspacio, EstadoDisponibilidad estado,
            LocalDate fechaFinNueva, LocalDate fechaInicioNueva,
            LocalTime horaFinNueva, LocalTime horaInicioNueva);
}
