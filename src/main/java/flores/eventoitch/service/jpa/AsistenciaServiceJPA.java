package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Asistencia;
import flores.eventoitch.Model.CodigoQR;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.Model.MetodoValidacion;
import flores.eventoitch.Model.Usuario;
import flores.eventoitch.repositorio.AsistenciaRepository;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IAsistenciaService;
import flores.eventoitch.service.ICodigoQRService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class AsistenciaServiceJPA implements IAsistenciaService {

    // Minutos antes de la hora de inicio en que ya se puede pasar asistencia
    private static final int MINUTOS_ANTES = 30;

    @Autowired
    private AsistenciaRepository repoAsistencia;

    @Autowired
    private ICodigoQRService codigoQRService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IAgendaService agendaService;

    // consultas

    @Override
    public List<Asistencia> buscarTodas() {
        return repoAsistencia.findAll(Sort.by(Sort.Direction.DESC, "fechaHoraEntrada"));
    }

    @Override
    public List<Asistencia> buscarPorEvento(Integer idEvento) {
        return repoAsistencia.findByEventoIdOrderByFechaHoraEntradaAsc(idEvento);
    }

    @Override
    public List<Asistencia> buscarPorInscripcion(Integer idInscripcion) {
        return repoAsistencia.findByInscripcionIdOrderByFechaHoraEntradaAsc(idInscripcion);
    }

    @Override
    public Asistencia buscarPorId(Integer id) {
        Optional<Asistencia> optional = repoAsistencia.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public List<Asistencia> buscarPorParticipante(Integer idUsuario) {
        return repoAsistencia.findByEstudianteIdOrderByFechaHoraEntradaDesc(idUsuario);
    }

    @Override
    public long contarAsistencias(Integer idInscripcion) {
        return repoAsistencia.countByInscripcionIdAndAsistio(idInscripcion, true);
    }

    @Override
    public boolean asistioElDia(Integer idInscripcion, LocalDate dia) {
        for (Asistencia asistencia : registrosDelDia(idInscripcion, dia)) {
            if (Boolean.TRUE.equals(asistencia.getAsistio())) {
                return true;
            }
        }
        return false;
    }

    // Los registros de una inscripcion en un dia (con asistio = true o false)
    private List<Asistencia> registrosDelDia(Integer idInscripcion, LocalDate dia) {
        // Del inicio del dia (00:00) al ultimo instante (23:59:59.999...)
        LocalDateTime desde = dia.atStartOfDay();
        LocalDateTime hasta = dia.atTime(LocalTime.MAX);
        return repoAsistencia.findByInscripcionIdAndFechaHoraEntradaBetween(idInscripcion, desde, hasta);
    }

    @Override
    public boolean registroAbierto(Evento evento) {
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
            return false;
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(evento.getId());
        if (agenda == null) {
            return false;
        }
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();
        // hoy tiene que ser un dia del evento (los fines de semana no habilitados no cuentan)
        if (!agenda.esDiaDelEvento(hoy)) {
            return false;
        }
        LocalDateTime abre = LocalDateTime.of(hoy, agenda.getHoraInicio()).minusMinutes(MINUTOS_ANTES);
        LocalDateTime cierra = LocalDateTime.of(hoy, agenda.getHoraFin());
        return !ahora.isBefore(abre) && !ahora.isAfter(cierra);
    }

    // registrar con qr

    @Override
    public String registrarConQR(String codigoHash) {
        // 1) El codigo debe existir
        if (codigoHash == null || codigoHash.isBlank()) {
            return "Escribe o escanea un codigo QR";
        }
        CodigoQR codigo = codigoQRService.buscarPorCodigo(codigoHash);
        if (codigo == null) {
            return "El codigo QR no existe en el sistema";
        }
        // 2) Cada QR solo sirve una vez
        if (Boolean.TRUE.equals(codigo.getFueUsado())) {
            return "Este codigo QR ya se uso";
        }
        // 3) Cada QR es de un dia: solo sirve ese dia
        LocalDate hoy = LocalDate.now();
        if (!codigo.getFechaValida().equals(hoy)) {
            return "Este codigo QR es del dia " + Utileria.formatoFecha(codigo.getFechaValida())
                    + "; hoy no sirve";
        }

        // 4) Las mismas reglas que la asistencia manual (inscripcion, evento y horario)
        String error = registrar(codigo.getInscripcion(), MetodoValidacion.QR);
        if (error != null) {
            return error;
        }

        // 5) El QR queda usado
        codigo.setFueUsado(true);
        codigoQRService.guardar(codigo);
        return null;
    }

    // qr del evento
    // El organizador proyecta el QR del evento del dia; el participante lo escanea con su celular
    // (con su sesion iniciada) y se registra su asistencia

    @Override
    public String registrarConQRDelEvento(Integer idEvento, String codigo, Usuario usuario) {
        // 1) El codigo debe ser el del evento y el de hoy (el de ayer ya no sirve)
        LocalDate hoy = LocalDate.now();
        if (codigo == null || !codigo.equals(codigoQRService.codigoDelEvento(idEvento, hoy))) {
            return "Este código QR no es el del evento de hoy";
        }
        // 2) Quien lo escaneo debe estar registrado en el evento
        Inscripcion inscripcion = inscripcionService.buscarPorEventoYParticipante(idEvento, usuario.getId());
        if (inscripcion == null) {
            return "No estás registrado en este evento";
        }
        // 3) Las mismas reglas que la asistencia manual (inscripcion, evento y horario)
        String error = registrar(inscripcion, MetodoValidacion.QR);
        if (error != null) {
            return error;
        }
        // 4) Si tenia QR personal para hoy, tambien queda usado
        CodigoQR personal = codigoQRService.buscarPorInscripcionYDia(inscripcion.getId(), hoy);
        if (personal != null) {
            personal.setFueUsado(true);
            codigoQRService.guardar(personal);
        }
        return null;
    }

    // registrar manual

    @Override
    public String registrarManual(Integer idInscripcion) {
        Inscripcion inscripcion = inscripcionService.buscarPorId(idInscripcion);
        if (inscripcion == null) {
            return "No se encontro la inscripcion";
        }
        String error = registrar(inscripcion, MetodoValidacion.MANUAL);
        if (error != null) {
            return error;
        }
        // Si ya tenia QR para hoy, tambien queda usado (para que no lo vuelva a pasar)
        CodigoQR codigo = codigoQRService.buscarPorInscripcionYDia(idInscripcion, LocalDate.now());
        if (codigo != null) {
            codigo.setFueUsado(true);
            codigoQRService.guardar(codigo);
        }
        return null;
    }

    // registro rapido por numero de control

    @Override
    public String registrarPorNumeroControl(Integer idEvento, String numeroControl) {
        if (numeroControl == null || numeroControl.isBlank()) {
            return "Escribe el numero de control (o RFC)";
        }
        Inscripcion inscripcion = inscripcionService.buscarPorEventoYNumeroControl(idEvento, numeroControl.trim());
        if (inscripcion == null) {
            return "Nadie con el numero de control " + numeroControl.trim() + " esta registrado en este evento";
        }
        // Mismas reglas que el registro manual (y deja usado su QR de hoy)
        return registrarManual(inscripcion.getId());
    }

    // pase de lista (varios a la vez)

    @Override
    public int registrarVarios(List<Integer> idsInscripcion, List<String> errores) {
        int registrados = 0;
        if (idsInscripcion == null) {
            return 0;
        }
        for (Integer idInscripcion : idsInscripcion) {
            String error = registrarManual(idInscripcion);
            if (error == null) {
                registrados++;
            } else {
                errores.add(error);
            }
        }
        return registrados;
    }

    // reglas en comun
    // Revisa que la persona pueda entrar hoy y guarda la asistencia
    private String registrar(Inscripcion inscripcion, MetodoValidacion metodo) {

        // 1) Debe tener lugar en el evento
        if (inscripcion.getEstado() != EstadoInscripcion.INSCRITO) {
            return inscripcion.getEstudiante().getNombre() + " no tiene lugar en el evento (su inscripcion esta "
                    + inscripcion.getEstado() + ")";
        }
        // 2) El evento no debe estar cancelado ni finalizado
        if (inscripcion.getEvento().getEstado() == EstadoEvento.CANCELADO
                || inscripcion.getEvento().getEstado() == EstadoEvento.FINALIZADO) {
            return "El evento esta " + inscripcion.getEvento().getEstado();
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId());
        if (agenda == null) {
            return "El evento no tiene horario en la agenda";
        }

        // 3) Hoy debe ser uno de los dias del evento (los sabados y domingos no habilitados no cuentan)
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();
        if (!agenda.esDiaDelEvento(hoy)) {
            return "Hoy no hay evento. El evento es " + Utileria.describirHorario(agenda);
        }

        // 4) Se puede entrar desde 30 minutos antes hasta la hora de fin.
        //    Llegar tarde si cuenta, mientras no haya terminado el horario del dia
        LocalDateTime abre = LocalDateTime.of(hoy, agenda.getHoraInicio()).minusMinutes(MINUTOS_ANTES);
        LocalDateTime cierra = LocalDateTime.of(hoy, agenda.getHoraFin());
        if (ahora.isBefore(abre)) {
            return "Todavia es temprano: la asistencia se abre a las " + abre.toLocalTime()
                    + " (30 minutos antes del inicio)";
        }
        if (ahora.isAfter(cierra)) {
            return "El horario de hoy ya termino (" + agenda.getHoraFin() + "); ya no se puede registrar asistencia";
        }

        // 5) Un solo registro por dia (si el administrador lo marco como "no asistio", solo el lo puede cambiar)
        if (!registrosDelDia(inscripcion.getId(), hoy).isEmpty()) {
            return inscripcion.getEstudiante().getNombre() + " ya tiene registrada su asistencia de hoy";
        }

        // 6) Todo bien: se guarda la asistencia
        Asistencia asistencia = new Asistencia();
        asistencia.setInscripcion(inscripcion);
        asistencia.setEvento(inscripcion.getEvento());
        asistencia.setEstudiante(inscripcion.getEstudiante());
        asistencia.setFechaHoraEntrada(ahora);
        asistencia.setMetodoValidacion(metodo);
        asistencia.setAsistio(true);
        repoAsistencia.save(asistencia);
        System.out.println("Asistencia registrada: " + asistencia);
        return null;
    }

    // solo el administrador

    @Override
    public String cambiarAsistio(Integer idAsistencia) {
        Asistencia asistencia = buscarPorId(idAsistencia);
        if (asistencia == null) {
            return "No se encontro el registro de asistencia";
        }
        // Si decia que si asistio, ahora dice que no (y al reves)
        asistencia.setAsistio(!Boolean.TRUE.equals(asistencia.getAsistio()));
        repoAsistencia.save(asistencia);
        System.out.println("Asistencia cambiada por el administrador: " + asistencia);
        return null;
    }

    @Override
    public void eliminarAsistencia(Integer idAsistencia) {
        if (repoAsistencia.existsById(idAsistencia)) {
            repoAsistencia.deleteById(idAsistencia);
        }
    }

    @Override
    public String registrarDiaPasado(Integer idEvento, String numeroControl, LocalDate dia) {
        if (numeroControl == null || numeroControl.isBlank() || dia == null) {
            return "Escribe el numero de control y el dia";
        }
        Inscripcion inscripcion = inscripcionService.buscarPorEventoYNumeroControl(idEvento, numeroControl.trim());
        if (inscripcion == null) {
            return "Nadie con el numero de control " + numeroControl.trim() + " esta registrado en este evento";
        }
        if (inscripcion.getEstado() != EstadoInscripcion.INSCRITO) {
            return inscripcion.getEstudiante().getNombre() + " no tiene lugar en el evento (su inscripcion esta "
                    + inscripcion.getEstado() + ")";
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(idEvento);
        if (agenda == null || !agenda.esDiaDelEvento(dia)) {
            return "El " + Utileria.formatoFecha(dia) + " no es un dia del evento";
        }
        // Dias futuros no: la asistencia de manana todavia no puede existir
        if (dia.isAfter(LocalDate.now())) {
            return "No se puede registrar la asistencia de un dia que todavia no llega";
        }
        if (!registrosDelDia(inscripcion.getId(), dia).isEmpty()) {
            return inscripcion.getEstudiante().getNombre() + " ya tiene un registro el " + Utileria.formatoFecha(dia)
                    + "; si esta mal, cambialo en la tabla de registros";
        }
        // Se guarda como si hubiera entrado a la hora de inicio de ese dia
        Asistencia asistencia = new Asistencia();
        asistencia.setInscripcion(inscripcion);
        asistencia.setEvento(inscripcion.getEvento());
        asistencia.setEstudiante(inscripcion.getEstudiante());
        asistencia.setFechaHoraEntrada(LocalDateTime.of(dia, agenda.getHoraInicio()));
        asistencia.setMetodoValidacion(MetodoValidacion.MANUAL);
        asistencia.setAsistio(true);
        repoAsistencia.save(asistencia);
        System.out.println("Asistencia de un dia pasado registrada por el administrador: " + asistencia);
        return null;
    }

    // busquedas

    @Override
    public List<Asistencia> buscarPorNombreEvento(String titulo) {
        return repoAsistencia.findByEventoTituloContainingOrderByFechaHoraEntradaDesc(titulo.trim());
    }

    @Override
    public List<Asistencia> buscarPorNombreParticipante(String nombre) {
        return repoAsistencia.findByEstudianteNombreContainingOrderByFechaHoraEntradaDesc(nombre.trim());
    }
}
