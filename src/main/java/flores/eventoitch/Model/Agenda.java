package flores.eventoitch.Model;

import jakarta.persistence.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedList;
import java.util.List;

// El horario de un evento: de que dia a que dia, de que hora a que hora y en que espacio.
// Cada evento tiene un solo registro en la agenda. Si dura varios dias, el horario se repite
// todos los dias (por ejemplo, del 10 al 13 de diciembre, de 10:00 a 14:00) y el resto del dia
// el espacio queda libre. Los sabados y domingos no se trabaja: se saltan, a menos que el
// administrador marque "permitirFinDeSemana". Tabla "agenda"
@Entity
@Table(name = "agenda")
public class Agenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Muchas agendas -> un evento (aunque la regla es que cada evento tenga solo una)
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Muchas agendas -> un espacio. Siempre es el mismo espacio que tiene el evento
    @ManyToOne
    @JoinColumn(name = "idEspacio")
    private Espacio espacio;

    // Primer y ultimo dia del evento. El input type="date" del HTML las manda como "2026-12-10"
    // y @DateTimeFormat le dice a Spring como convertirlas a LocalDate
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaInicio;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaFin;

    // Horario de cada dia. El input type="time" del HTML lo manda como "10:00"
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;

    // OCUPADO aparta el espacio y DISPONIBLE lo libera.
    // Todo horario nuevo nace OCUPADO
    @Enumerated(EnumType.STRING)
    private EstadoDisponibilidad estadoDisponibilidad = EstadoDisponibilidad.OCUPADO;

    // false (normal): los sabados y domingos que caigan dentro de las fechas no son dias del evento
    // (no hay QR ni asistencia y no cuentan para la constancia).
    // true: el administrador habilito los fines de semana para este evento
    private Boolean permitirFinDeSemana = false;

    // metodos de apoyo
    // No son columnas de la tabla: se calculan con los datos de arriba.
    // Thymeleaf tambien los puede usar, por ejemplo ${agenda.totalDias}

    // true si el dia es sabado o domingo. getDayOfWeek() regresa el dia de la semana (monday... sunday)
    public static boolean esFinDeSemana(LocalDate dia) {
        return dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    // true si ese dia hay evento: esta entre la fecha de inicio y la de fin, y no es fin de semana
    // (o si es fin de semana, el administrador lo permitio)
    public boolean esDiaDelEvento(LocalDate dia) {
        if (fechaInicio == null || fechaFin == null || dia.isBefore(fechaInicio) || dia.isAfter(fechaFin)) {
            return false;
        }
        return Boolean.TRUE.equals(permitirFinDeSemana) || !esFinDeSemana(dia);
    }

    // Lista con los dias en que si hay evento, del primero al ultimo.
    // Del viernes 11 al lunes 14 (sin fines de semana habilitados) son: viernes 11 y lunes 14
    public List<LocalDate> getDiasDelEvento() {
        List<LocalDate> dias = new LinkedList<LocalDate>();
        if (fechaInicio == null || fechaFin == null) {
            return dias;
        }
        LocalDate dia = fechaInicio;
        while (!dia.isAfter(fechaFin)) {
            if (esDiaDelEvento(dia)) {
                dias.add(dia);
            }
            dia = dia.plusDays(1);   // plusDays(1) = el dia siguiente
        }
        return dias;
    }

    // Cuantos dias dura el evento: solo cuentan los dias en que hay evento
    public long getTotalDias() {
        return getDiasDelEvento().size();
    }

    // Momento exacto en que empieza el evento (primer dia + hora de inicio)
    public LocalDateTime getMomentoInicio() {
        return LocalDateTime.of(fechaInicio, horaInicio);
    }

    // Momento exacto en que termina el evento (ultimo dia + hora de fin)
    public LocalDateTime getMomentoFin() {
        return LocalDateTime.of(fechaFin, horaFin);
    }

    // true si el evento ya empezo (ya paso su primer dia a la hora de inicio)
    public boolean isYaInicio() {
        return !LocalDateTime.now().isBefore(getMomentoInicio());
    }

    // true si el evento ya termino (ya paso su ultimo dia a la hora de fin)
    public boolean isYaTermino() {
        return !LocalDateTime.now().isBefore(getMomentoFin());
    }

    // true si este horario choca con otro: tienen algun dia de evento en comun Y las horas se enciman.
    // Del 10 al 13 de 10:00 a 14:00 y del 12 al 15 de 13:00 a 16:00 si chocan (12 y 13 de 13:00 a 14:00).
    // Del 10 al 13 de 10:00 a 14:00 y del 10 al 13 de 16:00 a 18:00 no chocan.
    // Un evento de lunes a viernes y otro el sabado tampoco chocan, aunque sus fechas se toquen
    public boolean chocaCon(Agenda otra) {
        boolean horasSeEnciman = horaInicio.isBefore(otra.getHoraFin()) && horaFin.isAfter(otra.getHoraInicio());
        if (!horasSeEnciman) {
            return false;
        }
        for (LocalDate dia : getDiasDelEvento()) {
            if (otra.esDiaDelEvento(dia)) {
                return true;
            }
        }
        return false;
    }

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Evento getEvento() {
        return evento;
    }

    public void setEvento(Evento evento) {
        this.evento = evento;
    }

    public Espacio getEspacio() {
        return espacio;
    }

    public void setEspacio(Espacio espacio) {
        this.espacio = espacio;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public Boolean getPermitirFinDeSemana() {
        return permitirFinDeSemana;
    }

    public void setPermitirFinDeSemana(Boolean permitirFinDeSemana) {
        this.permitirFinDeSemana = permitirFinDeSemana;
    }

    public EstadoDisponibilidad getEstadoDisponibilidad() {
        return estadoDisponibilidad;
    }

    public void setEstadoDisponibilidad(EstadoDisponibilidad estadoDisponibilidad) {
        this.estadoDisponibilidad = estadoDisponibilidad;
    }

    // Para imprimir el horario en la consola.
    // Del evento y del espacio solo pongo el id para que no salga un texto enorme
    @Override
    public String toString() {
        return "Agenda [id=" + id + ", evento=" + (evento != null ? evento.getId() : null)
                + ", espacio=" + (espacio != null ? espacio.getId() : null)
                + ", fechaInicio=" + fechaInicio + ", fechaFin=" + fechaFin
                + ", horaInicio=" + horaInicio + ", horaFin=" + horaFin
                + ", estadoDisponibilidad=" + estadoDisponibilidad
                + ", permitirFinDeSemana=" + permitirFinDeSemana + "]";
    }
}
