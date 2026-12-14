package flores.eventoitch.service;

import flores.eventoitch.Model.Agenda;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// Lo que se puede hacer con la agenda (horarios); lo implementa AgendaServiceJPA
public interface IAgendaService {

    // Todas, ordenadas por fecha y hora
    List<Agenda> buscarTodasAgendas();

    Agenda buscarAgendaPorId(Integer id);

    // Horarios de un evento (para el detalle del evento)
    List<Agenda> buscarAgendasPorEvento(Integer idEvento);

    // Horarios de eventos que estan pasando hoy o que todavia no empiezan (sin cancelados ni finalizados).
    // Es lo que se ve en la pagina de inicio, aun sin iniciar sesion
    List<Agenda> buscarPresentesYFuturas();

    // el horario de un evento (cada evento tiene uno), o null si todavia no tiene
    Agenda buscarAgendaDeEvento(Integer idEvento);

    // ---- Busquedas ----
    List<Agenda> buscarPorFecha(LocalDate fecha);

    List<Agenda> buscarPorRangoFechas(LocalDate fechaInicio, LocalDate fechaFin);

    List<Agenda> buscarPorHora(LocalTime hora);

    List<Agenda> buscarPorRangoHoras(LocalTime desde, LocalTime hasta);

    List<Agenda> buscarPorNombreEvento(String titulo);

    List<Agenda> buscarPorEspacio(String nombreEspacio);

    // Guarda (nueva o editada). Regresa null si todo bien, o el texto del error
    String guardarAgenda(Agenda agenda);

    // Borrado real (Agenda no lleva estatus)
    void eliminarAgenda(Integer id);
}
