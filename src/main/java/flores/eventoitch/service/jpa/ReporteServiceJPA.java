package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Asistencia;
import flores.eventoitch.Model.Constancia;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.Reporte;
import flores.eventoitch.Model.ReporteDetalle;
import flores.eventoitch.Model.TipoReporte;
import flores.eventoitch.Model.TipoUsuario;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.AgendaRepository;
import flores.eventoitch.repositorio.AsistenciaRepository;
import flores.eventoitch.repositorio.ConstanciaRepository;
import flores.eventoitch.repositorio.InscripcionRepository;
import flores.eventoitch.repositorio.ReporteDetalleRepository;
import flores.eventoitch.repositorio.ReporteRepository;
import flores.eventoitch.service.IReporteService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Todos los datos de los reportes salen de consultas JPA de los repositorios (metodos findBy... y countBy...),
// igual que las busquedas de empleosJPA. Aqui solo se juntan y se cuentan en Java
@Service
public class ReporteServiceJPA implements IReporteService {

    @Autowired
    private ReporteRepository repoReporte;

    @Autowired
    private ReporteDetalleRepository repoDetalle;

    @Autowired
    private AgendaRepository repoAgenda;

    @Autowired
    private AsistenciaRepository repoAsistencia;

    @Autowired
    private InscripcionRepository repoInscripcion;

    @Autowired
    private ConstanciaRepository repoConstancia;

    @Override
    public List<Reporte> buscarReportesDe(Usuario usuario) {
        if (usuario.esTipo(TipoUsuario.ADMINISTRADOR)) {
            return repoReporte.findAll(Sort.by(Sort.Direction.DESC, "fechaGeneracion", "id"));
        }
        return repoReporte.findByUsuarioIdOrderByFechaGeneracionDesc(usuario.getId());
    }

    @Override
    public Reporte buscarPorId(Integer id) {
        Optional<Reporte> optional = repoReporte.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public Reporte generar(TipoReporte tipo, LocalDate desde, LocalDate hasta,
                           String evento, String categoria, String organizador, Usuario usuario) {
        // Los filtros que no se escribieron se cambian por "" para que no filtren nada
        evento = limpiar(evento);
        categoria = limpiar(categoria);
        organizador = limpiar(organizador);

        // 1) Consulta JPA: los horarios con algun dia dentro del rango que cumplen los filtros.
        //    El organizador solo ve sus eventos (se busca por su id y el filtro de organizador no aplica)
        List<Agenda> agendas;
        if (usuario.esTipo(TipoUsuario.ADMINISTRADOR)) {
            agendas = repoAgenda.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEventoTituloContainingAndEventoCategoriaNombreContainingAndEventoOrganizadorNombreContainingOrderByFechaInicioAsc(
                    hasta, desde, evento, categoria, organizador);
        } else {
            organizador = "";
            agendas = repoAgenda.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEventoTituloContainingAndEventoCategoriaNombreContainingAndEventoOrganizadorIdOrderByFechaInicioAsc(
                    hasta, desde, evento, categoria, usuario.getId());
        }

        // 2) Las asistencias se buscan desde las 00:00 del primer dia hasta las 23:59:59 del ultimo
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.atTime(23, 59, 59);

        // Aqui se van juntando los id de las personas que asistieron, sin repetir
        List<Integer> personasDelPeriodo = new LinkedList<Integer>();

        // 3) Se arman los renglones segun el tipo de reporte
        List<ReporteDetalle> detalles;
        if (tipo == TipoReporte.ASISTENCIA_POR_EVENTO) {
            detalles = asistenciaPorEvento(agendas, inicio, fin, personasDelPeriodo);
        } else if (tipo == TipoReporte.PARTICIPACION_POR_CATEGORIA) {
            detalles = participacionPorCategoria(agendas, inicio, fin, personasDelPeriodo);
        } else if (tipo == TipoReporte.EVENTOS_POR_ESTADO) {
            detalles = eventosPorEstado(agendas, inicio, fin, personasDelPeriodo);
        } else {
            detalles = participacionPorTipoUsuario(agendas, inicio, fin, personasDelPeriodo);
        }

        // 4) El reporte con sus datos (todavia sin guardar)
        Reporte reporte = new Reporte();
        reporte.setTipoReporte(tipo);
        reporte.setFechaDesde(desde);
        reporte.setFechaHasta(hasta);
        reporte.setFiltroEvento(evento);
        reporte.setFiltroCategoria(categoria);
        reporte.setFiltroOrganizador(organizador);
        reporte.setParametrosFiltro(describirFiltros(desde, hasta, evento, categoria, organizador, usuario));
        reporte.setFechaGeneracion(LocalDateTime.now());
        reporte.setUsuario(usuario);
        reporte.setDetalles(detalles);
        reporte.setPersonasDistintas(personasDelPeriodo.size());
        return reporte;
    }

    @Override
    public void guardar(Reporte reporte) {
        // Primero el reporte, para que tenga su id, y despues cada renglon con la llave foranea a ese reporte
        repoReporte.save(reporte);
        for (ReporteDetalle detalle : reporte.getDetalles()) {
            detalle.setReporte(reporte);
            repoDetalle.save(detalle);
        }
        System.out.println("Reporte guardado: " + reporte);
    }

    // 1) asistencia por evento
    // Un renglon por evento: inscritos, personas que asistieron, asistencias y constancias
    private List<ReporteDetalle> asistenciaPorEvento(List<Agenda> agendas, LocalDateTime inicio, LocalDateTime fin,
                                                     List<Integer> personasDelPeriodo) {
        Map<Integer, ReporteDetalle> renglones = new LinkedHashMap<Integer, ReporteDetalle>();
        for (Agenda agenda : agendas) {
            Evento evento = agenda.getEvento();
            // Si un evento tuviera dos horarios en el rango, solo se cuenta una vez
            if (renglones.containsKey(evento.getId())) {
                continue;
            }
            ReporteDetalle detalle = new ReporteDetalle();
            detalle.setNombre(evento.getTitulo());
            detalle.setDescripcion(Utileria.formatoFecha(agenda.getFechaInicio()) + " - "
                    + Utileria.formatoFecha(agenda.getFechaFin()) + " · "
                    + evento.getOrganizador().getNombre() + " " + evento.getOrganizador().getApellidos());
            sumarEvento(detalle, evento, inicio, fin, personasDelPeriodo);
            renglones.put(evento.getId(), detalle);
        }
        return new LinkedList<ReporteDetalle>(renglones.values());
    }

    // 2) participacion por categoria
    // Un renglon por categoria. LinkedHashMap guarda pares clave -> valor y respeta el orden en que se agregan
    private List<ReporteDetalle> participacionPorCategoria(List<Agenda> agendas, LocalDateTime inicio, LocalDateTime fin,
                                                           List<Integer> personasDelPeriodo) {
        Map<String, ReporteDetalle> renglones = new LinkedHashMap<String, ReporteDetalle>();
        for (Evento evento : eventosSinRepetir(agendas)) {
            ReporteDetalle detalle = renglon(renglones, evento.getCategoria().getNombre());
            sumarEvento(detalle, evento, inicio, fin, personasDelPeriodo);
        }
        return new LinkedList<ReporteDetalle>(renglones.values());
    }

    // 3) eventos por estado
    // Un renglon por cada estado, aunque no tenga eventos (asi se ve que hay 0 cancelados, por ejemplo).
    // EstadoEvento.values() regresa todos los valores del enum (PROGRAMADO, EN_RIESGO, ...)
    private List<ReporteDetalle> eventosPorEstado(List<Agenda> agendas, LocalDateTime inicio, LocalDateTime fin,
                                                  List<Integer> personasDelPeriodo) {
        Map<String, ReporteDetalle> renglones = new LinkedHashMap<String, ReporteDetalle>();
        for (EstadoEvento estado : EstadoEvento.values()) {
            renglon(renglones, estado.name().replace("_", " "));
        }
        for (Evento evento : eventosSinRepetir(agendas)) {
            ReporteDetalle detalle = renglon(renglones, evento.getEstado().name().replace("_", " "));
            sumarEvento(detalle, evento, inicio, fin, personasDelPeriodo);
        }
        return new LinkedList<ReporteDetalle>(renglones.values());
    }

    // 4) participacion por tipo de usuario
    // Un renglon por tipo (ESTUDIANTE, DOCENTE, INVITADO...). Aqui no se usa sumarEvento porque
    // cada inscripcion, asistencia y constancia se suma al renglon del tipo de esa persona
    private List<ReporteDetalle> participacionPorTipoUsuario(List<Agenda> agendas, LocalDateTime inicio, LocalDateTime fin,
                                                             List<Integer> personasDelPeriodo) {
        Map<String, ReporteDetalle> renglones = new LinkedHashMap<String, ReporteDetalle>();
        for (Evento evento : eventosSinRepetir(agendas)) {
            // Inscritos del evento
            for (Inscripcion inscripcion : repoInscripcion.findByEventoIdAndEstadoOrderByFechaInscripcionAscIdAsc(
                    evento.getId(), EstadoInscripcion.INSCRITO)) {
                ReporteDetalle detalle = renglon(renglones, inscripcion.getEstudiante().getTipoUsuario().getNombre());
                detalle.setInscritos(detalle.getInscritos() + 1);
            }
            // Asistencias del evento dentro del rango; cada persona cuenta una vez por evento
            List<Integer> personasDelEvento = new LinkedList<Integer>();
            for (Asistencia asistencia : repoAsistencia.findByEventoIdAndAsistioAndFechaHoraEntradaBetween(
                    evento.getId(), true, inicio, fin)) {
                Usuario persona = asistencia.getEstudiante();
                ReporteDetalle detalle = renglon(renglones, persona.getTipoUsuario().getNombre());
                detalle.setAsistencias(detalle.getAsistencias() + 1);
                if (!personasDelEvento.contains(persona.getId())) {
                    personasDelEvento.add(persona.getId());
                    detalle.setPersonas(detalle.getPersonas() + 1);
                }
                if (!personasDelPeriodo.contains(persona.getId())) {
                    personasDelPeriodo.add(persona.getId());
                }
            }
            // Constancias del evento
            for (Constancia constancia : repoConstancia.findByEventoIdOrderByFolioUnicoAsc(evento.getId())) {
                ReporteDetalle detalle = renglon(renglones, constancia.getEstudiante().getTipoUsuario().getNombre());
                detalle.setConstancias(detalle.getConstancias() + 1);
            }
        }
        return new LinkedList<ReporteDetalle>(renglones.values());
    }

    // metodos de apoyo

    // Suma al renglon lo de un evento: inscritos, personas que asistieron, asistencias y constancias
    private void sumarEvento(ReporteDetalle detalle, Evento evento, LocalDateTime inicio, LocalDateTime fin,
                             List<Integer> personasDelPeriodo) {
        detalle.setEventos(detalle.getEventos() + 1);

        // Consulta JPA: cuantos inscritos (estado INSCRITO) tiene el evento
        long inscritos = repoInscripcion.countByEventoIdAndEstado(evento.getId(), EstadoInscripcion.INSCRITO);
        detalle.setInscritos(detalle.getInscritos() + (int) inscritos);

        // Consulta JPA: las asistencias del evento entre las dos fechas (solo las que dicen asistio = true)
        List<Asistencia> asistencias = repoAsistencia.findByEventoIdAndAsistioAndFechaHoraEntradaBetween(
                evento.getId(), true, inicio, fin);
        detalle.setAsistencias(detalle.getAsistencias() + asistencias.size());

        // Personas que fueron al menos un dia: cada persona se cuenta una sola vez aunque haya ido varios dias
        List<Integer> personasDelEvento = new LinkedList<Integer>();
        for (Asistencia asistencia : asistencias) {
            Integer idPersona = asistencia.getEstudiante().getId();
            if (!personasDelEvento.contains(idPersona)) {
                personasDelEvento.add(idPersona);
            }
            if (!personasDelPeriodo.contains(idPersona)) {
                personasDelPeriodo.add(idPersona);
            }
        }
        detalle.setPersonas(detalle.getPersonas() + personasDelEvento.size());

        // Consulta JPA: cuantas constancias tiene el evento
        detalle.setConstancias(detalle.getConstancias() + (int) repoConstancia.countByEventoId(evento.getId()));
    }

    // Los eventos de la lista de horarios, sin repetir ninguno
    private List<Evento> eventosSinRepetir(List<Agenda> agendas) {
        List<Evento> eventos = new LinkedList<Evento>();
        List<Integer> ids = new LinkedList<Integer>();
        for (Agenda agenda : agendas) {
            if (!ids.contains(agenda.getEvento().getId())) {
                ids.add(agenda.getEvento().getId());
                eventos.add(agenda.getEvento());
            }
        }
        return eventos;
    }

    // Regresa el renglon con ese nombre; si todavia no existe, lo crea y lo agrega al mapa
    private ReporteDetalle renglon(Map<String, ReporteDetalle> renglones, String nombre) {
        if (!renglones.containsKey(nombre)) {
            ReporteDetalle detalle = new ReporteDetalle();
            detalle.setNombre(nombre);
            renglones.put(nombre, detalle);
        }
        return renglones.get(nombre);
    }

    // null o con espacios -> texto limpio ("" si no se escribio nada)
    private String limpiar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim();
    }

    // "Del 01/11/2026 al 20/11/2026, evento contiene "taller" (todos los eventos)"
    private String describirFiltros(LocalDate desde, LocalDate hasta, String evento, String categoria,
                                    String organizador, Usuario usuario) {
        String texto = "Del " + Utileria.formatoFecha(desde) + " al " + Utileria.formatoFecha(hasta);
        if (!evento.isEmpty()) {
            texto += ", evento contiene \"" + evento + "\"";
        }
        if (!categoria.isEmpty()) {
            texto += ", categoría contiene \"" + categoria + "\"";
        }
        if (!organizador.isEmpty()) {
            texto += ", organizador contiene \"" + organizador + "\"";
        }
        if (usuario.esTipo(TipoUsuario.ADMINISTRADOR)) {
            return texto + " (todos los organizadores)";
        }
        return texto + " (eventos de " + usuario.getNombre() + " " + usuario.getApellidos() + ")";
    }
}
