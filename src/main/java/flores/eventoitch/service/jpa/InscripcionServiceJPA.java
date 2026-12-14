package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.InscripcionRepository;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.service.IUsuarioService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

@Service
public class InscripcionServiceJPA implements IInscripcionService {

    // Estados que "apartan" algo en el evento: un lugar, un turno en la lista de espera
    // o una solicitud que todavia no se revisa
    private static final List<EstadoInscripcion> ESTADOS_ACTIVOS =
            List.of(EstadoInscripcion.INSCRITO, EstadoInscripcion.EN_LISTA_ESPERA, EstadoInscripcion.SOLICITADA);

    @Autowired
    private InscripcionRepository repoInscripcion;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private INotificacionService notificacionService;

    // consultas

    @Override
    public List<Inscripcion> buscarTodas() {
        return repoInscripcion.findAll(Sort.by(Sort.Direction.ASC, "fechaInscripcion", "id"));
    }

    @Override
    public Inscripcion buscarPorId(Integer id) {
        Optional<Inscripcion> optional = repoInscripcion.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public List<Inscripcion> buscarPorEvento(Integer idEvento) {
        return repoInscripcion.findByEventoIdOrderByFechaInscripcionAscIdAsc(idEvento);
    }

    @Override
    public List<Inscripcion> buscarPorEventoYEstado(Integer idEvento, EstadoInscripcion estado) {
        return repoInscripcion.findByEventoIdAndEstadoOrderByFechaInscripcionAscIdAsc(idEvento, estado);
    }

    @Override
    public List<Inscripcion> buscarPorParticipante(Integer idUsuario) {
        return repoInscripcion.findByEstudianteIdOrderByFechaInscripcionDesc(idUsuario);
    }

    @Override
    public Inscripcion buscarPorEventoYParticipante(Integer idEvento, Integer idUsuario) {
        return repoInscripcion.findByEventoIdAndEstudianteId(idEvento, idUsuario);
    }

    @Override
    public Inscripcion buscarPorEventoYNumeroControl(Integer idEvento, String numeroControl) {
        return repoInscripcion.findByEventoIdAndEstudianteNumeroControl(idEvento, numeroControl);
    }

    @Override
    public long contarInscritos(Integer idEvento) {
        return repoInscripcion.countByEventoIdAndEstado(idEvento, EstadoInscripcion.INSCRITO);
    }

    @Override
    public int posicionEnListaEspera(Inscripcion inscripcion) {
        if (inscripcion.getEstado() != EstadoInscripcion.EN_LISTA_ESPERA) {
            return 0;
        }
        // La lista ya viene ordenada por orden de llegada: su posicion es su lugar en la lista + 1
        List<Inscripcion> espera = buscarPorEventoYEstado(inscripcion.getEvento().getId(),
                EstadoInscripcion.EN_LISTA_ESPERA);
        for (int i = 0; i < espera.size(); i++) {
            if (espera.get(i).getId().equals(inscripcion.getId())) {
                return i + 1;
            }
        }
        return 0;
    }

    @Override
    public boolean aceptaInscripciones(Evento evento) {
        if (evento == null || evento.getEstado() == EstadoEvento.CANCELADO
                || evento.getEstado() == EstadoEvento.FINALIZADO) {
            return false;
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
        return agenda != null && !agenda.isYaInicio();
    }

    @Override
    public boolean sePuedeDarDeBaja(Inscripcion inscripcion) {
        if (!ESTADOS_ACTIVOS.contains(inscripcion.getEstado())) {
            return false;
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId());
        return agenda == null || !agenda.isYaInicio();
    }

    @Override
    public boolean estaRegistrado(Integer idEvento, Integer idUsuario) {
        Inscripcion inscripcion = repoInscripcion.findByEventoIdAndEstudianteId(idEvento, idUsuario);
        return inscripcion != null && ESTADOS_ACTIVOS.contains(inscripcion.getEstado());
    }

    @Override
    public boolean participaEnEventos(Integer idUsuario) {
        return !repoInscripcion.findByEstudianteIdAndEstadoIn(idUsuario, List.of(EstadoInscripcion.INSCRITO)).isEmpty();
    }

    @Override
    public List<Inscripcion> buscarSolicitudesPendientes() {
        return repoInscripcion.findByEstadoOrderByFechaInscripcionAscIdAsc(EstadoInscripcion.SOLICITADA);
    }

    // inscribir

    // Inscripcion directa: el estudiante a si mismo, o el organizador/administrador a alguien
    @Override
    public String inscribir(Integer idEvento, Integer idUsuario) {
        Evento evento = idEvento != null ? eventoService.buscarEventoPorId(idEvento) : null;
        Usuario usuario = idUsuario != null ? usuarioService.buscarUsuarioPorId(idUsuario) : null;
        Inscripcion inscripcion = null;
        if (evento != null && usuario != null) {
            inscripcion = repoInscripcion.findByEventoIdAndEstudianteId(evento.getId(), usuario.getId());
        }

        String error = revisarReglas(evento, usuario, inscripcion, false);
        if (error != null) {
            return error;
        }
        // Si ya se habia dado de baja (o lo habian rechazado), reutilizo su registro
        if (inscripcion == null) {
            inscripcion = new Inscripcion();
            inscripcion.setEvento(evento);
            inscripcion.setEstudiante(usuario);
        }
        asignarLugar(inscripcion);
        return null;
    }

    // solicitudes

    // Docente, invitado u organizador: no entra directo, manda una solicitud
    @Override
    public String solicitar(Integer idEvento, Integer idUsuario) {
        Evento evento = idEvento != null ? eventoService.buscarEventoPorId(idEvento) : null;
        Usuario usuario = idUsuario != null ? usuarioService.buscarUsuarioPorId(idUsuario) : null;
        Inscripcion inscripcion = null;
        if (evento != null && usuario != null) {
            inscripcion = repoInscripcion.findByEventoIdAndEstudianteId(evento.getId(), usuario.getId());
        }

        String error = revisarReglas(evento, usuario, inscripcion, false);
        if (error != null) {
            return error;
        }
        if (inscripcion == null) {
            inscripcion = new Inscripcion();
            inscripcion.setEvento(evento);
            inscripcion.setEstudiante(usuario);
        }
        // La solicitud no aparta lugar: solo queda SOLICITADA hasta que la revisen
        inscripcion.setEstado(EstadoInscripcion.SOLICITADA);
        inscripcion.setFechaInscripcion(LocalDateTime.now());
        inscripcion.setRecordatorioEnviado(false);
        repoInscripcion.save(inscripcion);

        String nombre = usuario.getNombre() + " " + usuario.getApellidos()
                + " (" + usuario.getTipoUsuario().getNombre() + ")";
        String mensaje = nombre + " solicita inscribirse a " + evento.getTitulo()
                + ". Revísala en Inscripciones > Solicitudes para aceptarla o rechazarla.";
        // Aviso al organizador del evento y a los administradores
        notificacionService.enviar(evento.getOrganizador(), "Nueva solicitud de inscripción", mensaje);
        notificacionService.enviarAAdministradores("Nueva solicitud de inscripción", mensaje);
        notificacionService.enviar(usuario, "Solicitud enviada",
                "Tu solicitud para " + evento.getTitulo() + " se envió al organizador. Te avisaremos cuando la revise.");
        System.out.println("Solicitud guardada: " + inscripcion);
        return null;
    }

    @Override
    public String aceptarSolicitud(Integer idInscripcion) {
        Inscripcion inscripcion = buscarPorId(idInscripcion);
        if (inscripcion == null || inscripcion.getEstado() != EstadoInscripcion.SOLICITADA) {
            return "La solicitud ya no esta pendiente";
        }
        // Las mismas reglas que una inscripcion directa (la solicitud que se acepta no cuenta como duplicado)
        String error = revisarReglas(inscripcion.getEvento(), inscripcion.getEstudiante(), inscripcion, true);
        if (error != null) {
            return error;
        }
        // Entra con la hora en que se acepto: si ya no hay cupo, va al final de la lista de espera
        asignarLugar(inscripcion);
        return null;
    }

    @Override
    public String rechazarSolicitud(Integer idInscripcion) {
        Inscripcion inscripcion = buscarPorId(idInscripcion);
        if (inscripcion == null || inscripcion.getEstado() != EstadoInscripcion.SOLICITADA) {
            return "La solicitud ya no esta pendiente";
        }
        inscripcion.setEstado(EstadoInscripcion.RECHAZADA);
        repoInscripcion.save(inscripcion);
        notificacionService.enviar(inscripcion.getEstudiante(), "Solicitud rechazada",
                "Tu solicitud para " + inscripcion.getEvento().getTitulo()
                        + " fue rechazada. Si lo necesitas, puedes volver a solicitarla.");
        return null;
    }

    // reglas en comun
    // Las reglas se revisan en orden; en cuanto una falla, regreso su mensaje.
    // "existente" es el registro que la persona ya tiene en el evento (o null).
    // "aceptando" = true cuando se esta aceptando su solicitud (esa solicitud no cuenta como duplicado)
    private String revisarReglas(Evento evento, Usuario usuario, Inscripcion existente, boolean aceptando) {

        // 1) El evento debe existir y seguir abierto (ni cancelado ni finalizado)
        if (evento == null) {
            return "Selecciona un evento valido";
        }
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
            return "El evento " + evento.getTitulo() + " esta " + evento.getEstado()
                    + " y ya no recibe inscripciones";
        }

        // 2) Debe tener su horario en la agenda y todavia no haber empezado
        Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
        if (agenda == null) {
            return "El evento " + evento.getTitulo() + " todavia no tiene horario en la agenda";
        }
        if (agenda.isYaInicio()) {
            return "El evento " + evento.getTitulo() + " ya comenzo; ya no se aceptan inscripciones";
        }

        // 3) La persona debe existir, estar activa y poder inscribirse
        if (!usuarioService.puedeInscribirse(usuario)) {
            return "Selecciona un participante valido (estudiante, docente, invitado u organizador activo)";
        }
        // 3.1) Un organizador no participa en los eventos que el mismo organiza
        if (evento.getOrganizador() != null && evento.getOrganizador().getId().equals(usuario.getId())) {
            return usuario.getNombre() + " es el organizador de " + evento.getTitulo() + " y no puede inscribirse en el";
        }

        // 4) No puede inscribirse dos veces al mismo evento
        if (existente != null && ESTADOS_ACTIVOS.contains(existente.getEstado()) && !aceptando) {
            if (existente.getEstado() == EstadoInscripcion.SOLICITADA) {
                return usuario.getNombre() + " ya tiene una solicitud pendiente en este evento";
            }
            return usuario.getNombre() + " ya tiene un registro en este evento (" + existente.getEstado() + ")";
        }

        // 5) No puede estar en dos eventos a la misma hora.
        //    Reviso los eventos donde ya esta inscrito, en lista de espera o con solicitud pendiente
        List<Inscripcion> otras = repoInscripcion.findByEstudianteIdAndEstadoIn(usuario.getId(), ESTADOS_ACTIVOS);
        for (Inscripcion otra : otras) {
            Evento otroEvento = otra.getEvento();
            if (otroEvento.getId().equals(evento.getId())) {
                continue;   // es este mismo evento
            }
            if (otroEvento.getEstado() == EstadoEvento.CANCELADO || otroEvento.getEstado() == EstadoEvento.FINALIZADO) {
                continue;   // ese evento ya no cuenta
            }
            Agenda otraAgenda = agendaService.buscarAgendaDeEvento(otroEvento.getId());
            if (otraAgenda != null && agenda.chocaCon(otraAgenda)) {
                return usuario.getNombre() + " ya tiene un registro en " + otroEvento.getTitulo() + " ("
                        + Utileria.describirHorario(otraAgenda) + ") y se cruza con este evento";
            }
        }
        return null;
    }

    // Le da lugar a la persona: INSCRITO si hay cupo o EN_LISTA_ESPERA si ya no.
    // La fecha de inscripcion es la de ahora: si se habia dado de baja, vuelve a la fila como nuevo (al final)
    private void asignarLugar(Inscripcion inscripcion) {
        Evento evento = inscripcion.getEvento();
        Usuario usuario = inscripcion.getEstudiante();
        Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
        inscripcion.setFechaInscripcion(LocalDateTime.now());
        inscripcion.setRecordatorioEnviado(false);

        // Hay lugar si los inscritos todavia no llenan el cupo
        if (contarInscritos(evento.getId()) < evento.getCupoMaximo()) {
            inscripcion.setEstado(EstadoInscripcion.INSCRITO);
            repoInscripcion.save(inscripcion);
            notificacionService.enviar(usuario, "Inscripción confirmada",
                    "Tu lugar en " + evento.getTitulo() + " quedó confirmado: " + Utileria.describirHorario(agenda)
                            + ", en " + evento.getEspacio().getNombre()
                            + ". Para recibir tu constancia necesitas asistir al menos al "
                            + evento.getPorcentajeAsistencia() + "% de los días.");
        } else {
            inscripcion.setEstado(EstadoInscripcion.EN_LISTA_ESPERA);
            repoInscripcion.save(inscripcion);
            notificacionService.enviar(usuario, "Estás en lista de espera",
                    "El cupo de " + evento.getTitulo() + " está lleno. Quedaste en la lista de espera, posición "
                            + posicionEnListaEspera(inscripcion)
                            + ". Si alguien se da de baja antes de que empiece el evento, entras en su lugar y te avisamos.");
        }
        System.out.println("Inscripcion guardada: " + inscripcion);
    }

    // cancelar

    @Override
    public String cancelar(Integer idInscripcion) {
        Inscripcion inscripcion = buscarPorId(idInscripcion);
        if (inscripcion == null) {
            return "No se encontro la inscripcion";
        }
        if (!ESTADOS_ACTIVOS.contains(inscripcion.getEstado())) {
            return "Esta inscripcion ya estaba " + inscripcion.getEstado();
        }
        Evento evento = inscripcion.getEvento();
        Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
        if (agenda != null && agenda.isYaInicio()) {
            return "El evento " + evento.getTitulo() + " ya comenzo; ya no se pueden dar de baja inscripciones";
        }

        // Guardo si tenia lugar antes de cambiarle el estado
        boolean liberaLugar = inscripcion.getEstado() == EstadoInscripcion.INSCRITO;
        boolean eraSolicitud = inscripcion.getEstado() == EstadoInscripcion.SOLICITADA;

        inscripcion.setEstado(EstadoInscripcion.CANCELADO);
        repoInscripcion.save(inscripcion);
        if (eraSolicitud) {
            notificacionService.enviar(inscripcion.getEstudiante(), "Solicitud cancelada",
                    "Se canceló tu solicitud para " + evento.getTitulo() + ".");
        } else {
            notificacionService.enviar(inscripcion.getEstudiante(), "Inscripción cancelada",
                    "Se canceló tu registro en " + evento.getTitulo() + ".");
        }

        // Si dejo un lugar libre, la lista de espera se recorre
        if (liberaLugar) {
            promoverListaEspera(evento);
        }
        return null;
    }

    // lista de espera
    // Mientras haya lugares libres y gente esperando, entra el primero de la fila.
    // Como la lista esta ordenada por fecha de inscripcion, todos los demas "se recorren" solos:
    // el que era 2 ahora es 1, el 3 ahora es 2, etc.
    private void promoverListaEspera(Evento evento) {
        List<Inscripcion> espera = buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.EN_LISTA_ESPERA);
        long inscritos = contarInscritos(evento.getId());

        for (Inscripcion siguiente : espera) {
            if (inscritos >= evento.getCupoMaximo()) {
                break;   // ya no hay lugares
            }
            siguiente.setEstado(EstadoInscripcion.INSCRITO);
            repoInscripcion.save(siguiente);
            inscritos++;
            notificacionService.enviar(siguiente.getEstudiante(), "¡Se liberó un lugar! Ya estás dentro",
                    "Se abrió un lugar en " + evento.getTitulo()
                            + " y, como seguías en la lista de espera, ahora ya tienes lugar (INSCRITO).");
            System.out.println("Pasa de lista de espera a inscrito: " + siguiente);
        }
    }

    // cambios del evento

    @Override
    public void actualizarPorCambioDeEvento(Evento evento, EstadoEvento estadoAnterior, Integer cupoAnterior) {
        EstadoEvento estado = evento.getEstado();
        List<Inscripcion> activas = new LinkedList<Inscripcion>();
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.INSCRITO));
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.EN_LISTA_ESPERA));
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.SOLICITADA));

        // 1) Se cancelo: todas las inscripciones se cancelan y se avisa a todos
        if (estado == EstadoEvento.CANCELADO && estadoAnterior != EstadoEvento.CANCELADO) {
            for (Inscripcion inscripcion : activas) {
                inscripcion.setEstado(EstadoInscripcion.CANCELADO);
                repoInscripcion.save(inscripcion);
                notificacionService.enviar(inscripcion.getEstudiante(), "Evento cancelado",
                        "El evento " + evento.getTitulo() + " fue cancelado por el organizador. "
                                + "Tu registro quedó cancelado.");
            }
            return;
        }

        // 2) Se reprogramo o cambio de ubicacion: las inscripciones siguen igual, solo se avisa
        if (estado != estadoAnterior
                && (estado == EstadoEvento.REPROGRAMADO || estado == EstadoEvento.CAMBIO_UBICACION)) {
            String titulo = estado == EstadoEvento.REPROGRAMADO ? "Evento reprogramado" : "Cambio de lugar";
            String mensaje = "El evento " + evento.getTitulo() + " cambió a " + estado + ". Lugar: "
                    + evento.getEspacio().getNombre() + ". Tu registro sigue igual; revisa la fecha y el horario en la agenda.";
            for (Inscripcion inscripcion : activas) {
                notificacionService.enviar(inscripcion.getEstudiante(), titulo, mensaje);
            }
        }

        // 3) Subio el cupo: entran los primeros de la lista de espera (si el evento no ha empezado)
        if (cupoAnterior != null && evento.getCupoMaximo() > cupoAnterior) {
            Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
            if (agenda == null || !agenda.isYaInicio()) {
                promoverListaEspera(evento);
            }
        }
    }

    @Override
    public void avisarCambioDeLugar(Evento evento) {
        List<Inscripcion> activas = new LinkedList<Inscripcion>();
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.INSCRITO));
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.EN_LISTA_ESPERA));
        for (Inscripcion inscripcion : activas) {
            notificacionService.enviar(inscripcion.getEstudiante(), "Cambio de lugar",
                    "El evento " + evento.getTitulo() + " ahora será en " + evento.getEspacio().getNombre()
                            + " (" + evento.getEspacio().getUbicacionFisica() + "). Tu registro sigue igual.");
        }
    }

    @Override
    public void avisarCambioDeHorario(Evento evento, Agenda agenda) {
        List<Inscripcion> activas = new LinkedList<Inscripcion>();
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.INSCRITO));
        activas.addAll(buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.EN_LISTA_ESPERA));
        for (Inscripcion inscripcion : activas) {
            notificacionService.enviar(inscripcion.getEstudiante(), "Cambio de horario",
                    "El evento " + evento.getTitulo() + " ahora será " + Utileria.describirHorario(agenda)
                            + ", en " + evento.getEspacio().getNombre() + ".");
            // con la fecha nueva le toca otro recordatorio
            inscripcion.setRecordatorioEnviado(false);
            repoInscripcion.save(inscripcion);
        }
    }

    // revision de eventos
    // No hay un proceso que corra solo a cierta hora: esta revision se hace cada vez que
    // alguien abre una pagina del sistema (la llama RevisionAdvice). Asi, en cuanto alguien
    // entra despues de la hora de inicio, los que seguian en espera quedan SIN_CUPO

    @Override
    public void revisarEventos() {
        LocalDateTime ahora = LocalDateTime.now();

        for (Agenda agenda : agendaService.buscarTodasAgendas()) {
            Evento evento = agenda.getEvento();
            if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
                continue;
            }

            if (agenda.isYaInicio()) {
                // 0) Ya empezo: las solicitudes que nadie reviso a tiempo quedan rechazadas
                for (Inscripcion inscripcion : buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.SOLICITADA)) {
                    inscripcion.setEstado(EstadoInscripcion.RECHAZADA);
                    repoInscripcion.save(inscripcion);
                    notificacionService.enviar(inscripcion.getEstudiante(), "Solicitud sin revisar",
                            "El evento " + evento.getTitulo() + " ya comenzó y tu solicitud no se revisó a tiempo.");
                }
                // 1) Ya empezo: los que siguen esperando ya no alcanzaron lugar
                for (Inscripcion inscripcion : buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.EN_LISTA_ESPERA)) {
                    inscripcion.setEstado(EstadoInscripcion.SIN_CUPO);
                    repoInscripcion.save(inscripcion);
                    notificacionService.enviar(inscripcion.getEstudiante(), "No alcanzaste cupo",
                            "El evento " + evento.getTitulo() + " ya comenzó y no se liberó ningún lugar. "
                                    + "Tu registro quedó como SIN CUPO.");
                }
            } else if (!ahora.isBefore(agenda.getMomentoInicio().minusDays(1))) {
                // 2) Empieza en menos de 24 horas: recordatorio a los inscritos (una sola vez)
                for (Inscripcion inscripcion : buscarPorEventoYEstado(evento.getId(), EstadoInscripcion.INSCRITO)) {
                    if (!Boolean.TRUE.equals(inscripcion.getRecordatorioEnviado())) {
                        inscripcion.setRecordatorioEnviado(true);
                        repoInscripcion.save(inscripcion);
                        // Si el evento empieza hoy mismo, el aviso dice "hoy"; si no, "manana"
                        String cuando = agenda.getFechaInicio().equals(ahora.toLocalDate()) ? "hoy" : "mañana";
                        notificacionService.enviar(inscripcion.getEstudiante(), "Recordatorio: tu evento es " + cuando,
                                "Te recordamos que " + evento.getTitulo() + " es " + Utileria.describirHorario(agenda)
                                        + ", en " + evento.getEspacio().getNombre()
                                        + ". No olvides tu código QR de cada día.");
                    }
                }
            }
        }
    }

    // busquedas

    @Override
    public List<Inscripcion> buscarPorNombreEvento(String titulo) {
        return repoInscripcion.findByEventoTituloContainingOrderByFechaInscripcionAsc(titulo.trim());
    }

    @Override
    public List<Inscripcion> buscarPorNombreParticipante(String nombre) {
        return repoInscripcion.findByEstudianteNombreContainingOrderByFechaInscripcionAsc(nombre.trim());
    }

    @Override
    public List<Inscripcion> buscarListaEspera() {
        return repoInscripcion.findByEstadoOrderByFechaInscripcionAscIdAsc(EstadoInscripcion.EN_LISTA_ESPERA);
    }
}
