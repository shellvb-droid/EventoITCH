package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Clima;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.PronosticoClima;
import flores.eventoitch.repositorio.ClimaRepository;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IClimaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.util.Utileria;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClimaServiceJPA implements IClimaService {

    // Open-Meteo solo da pronostico de los proximos 16 dias (hoy + 15)
    private static final int DIAS_DE_PRONOSTICO = 15;

    @Autowired
    private ClimaRepository repoClima;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private INotificacionService notificacionService;

    // Direccion del microservicio y lugar del tecnologico (application.properties)
    @Value("${eventoitch.clima.url}")
    private String urlMicroservicio;

    @Value("${eventoitch.clima.ciudad}")
    private String ciudad;

    @Value("${eventoitch.clima.latitud}")
    private Double latitud;

    @Value("${eventoitch.clima.longitud}")
    private Double longitud;

    // Dia en que se hizo la revision automatica. Asi solo se hace una vez al dia
    // (si el microservicio esta apagado, no se intenta en cada pagina que se abre)
    private LocalDate ultimaRevision;

    @Override
    public List<Clima> buscarPorEvento(Integer idEvento) {
        return repoClima.findByEventoIdOrderByFechaPronosticoAsc(idEvento);
    }

    @Override
    public boolean tieneAlerta(Integer idEvento) {
        return repoClima.countByEventoIdAndAlertaRiesgo(idEvento, true) > 0;
    }

    // consultar un evento

    @Override
    public String consultarEvento(Integer idEvento) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null) {
            return "No se encontro el evento";
        }
        if (!Boolean.TRUE.equals(evento.getEsAlAireLibre())) {
            return "El evento " + evento.getTitulo() + " no es al aire libre; el clima no le afecta";
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(idEvento);
        if (agenda == null) {
            return "El evento todavia no tiene horario en la agenda";
        }

        // 1) Solo se pueden pedir los dias de hoy en adelante y hasta 15 dias despues
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(DIAS_DE_PRONOSTICO);
        LocalDate desde = agenda.getFechaInicio().isBefore(hoy) ? hoy : agenda.getFechaInicio();
        LocalDate hasta = agenda.getFechaFin().isAfter(limite) ? limite : agenda.getFechaFin();
        if (desde.isAfter(hasta)) {
            return "Todavia no hay pronostico para " + evento.getTitulo()
                    + ": solo se puede consultar el clima de los proximos 16 dias";
        }

        // 2) Se le pregunta al microservicio. RestClient hace la peticion GET y convierte el JSON
        //    que regresa en un arreglo de PronosticoClima (uno por dia)
        PronosticoClima[] pronosticos;
        try {
            String url = urlMicroservicio + "/api/clima/pronostico?latitud=" + latitud + "&longitud=" + longitud
                    + "&fechaInicio=" + desde + "&fechaFin=" + hasta;
            pronosticos = crearCliente().get().uri(url).retrieve().body(PronosticoClima[].class);
        } catch (RestClientException e) {
            System.out.println("No se pudo consultar el microservicio de clima: " + e.getMessage());
            return "No se pudo consultar el clima: el microservicio de clima no responde ("
                    + urlMicroservicio + "). Revisa que este encendido";
        }
        if (pronosticos == null) {
            return "El microservicio de clima no regreso datos";
        }

        // 3) Se borra el pronostico anterior del evento y se guarda el nuevo (solo los dias del evento)
        repoClima.deleteAll(repoClima.findByEventoIdOrderByFechaPronosticoAsc(idEvento));
        boolean hayRiesgo = false;
        String diasConRiesgo = "";
        for (PronosticoClima pronostico : pronosticos) {
            LocalDate dia = LocalDate.parse(pronostico.getFecha());
            if (!agenda.esDiaDelEvento(dia)) {
                continue;   // por ejemplo, un sabado que no es dia del evento
            }
            Clima clima = new Clima();
            clima.setEvento(evento);
            clima.setCiudad(ciudad);
            clima.setLatitud(latitud);
            clima.setLongitud(longitud);
            clima.setFechaPronostico(dia);
            clima.setTemperatura(pronostico.getTemperatura());
            clima.setProbabilidadLluvia(pronostico.getProbabilidadLluvia());
            clima.setCondicionClimatica(pronostico.getCondicionClimatica());
            clima.setVelocidadViento(pronostico.getVelocidadViento());
            clima.setFechaConsulta(LocalDateTime.now());
            clima.setAlertaRiesgo(Boolean.TRUE.equals(pronostico.getAlertaRiesgo()));
            repoClima.save(clima);
            if (clima.getAlertaRiesgo()) {
                hayRiesgo = true;
                diasConRiesgo += " " + Utileria.formatoFecha(dia) + " (" + clima.getCondicionClimatica()
                        + ", lluvia " + clima.getProbabilidadLluvia() + "%, viento " + clima.getVelocidadViento() + " km/h).";
            }
        }

        // 4) El sistema no cancela el evento: lo marca EN_RIESGO y el organizador decide
        //    (mantener, cambiar de lugar, reprogramar o cancelar)
        EstadoEvento estado = evento.getEstado();
        if (hayRiesgo && (estado == EstadoEvento.PROGRAMADO || estado == EstadoEvento.REPROGRAMADO
                || estado == EstadoEvento.CAMBIO_UBICACION)) {
            evento.setEstado(EstadoEvento.EN_RIESGO);
            eventoService.actualizar(evento);
            notificacionService.enviar(evento.getOrganizador(), "Evento en riesgo por condiciones meteorológicas",
                    "El pronóstico para " + evento.getTitulo() + " indica riesgo:" + diasConRiesgo
                            + " Entra a Clima para decidir si lo mantienes, lo cambias de lugar, lo reprogramas o lo cancelas.");
        } else if (!hayRiesgo && estado == EstadoEvento.EN_RIESGO) {
            // El pronostico mejoro: el sistema lo habia marcado en riesgo y ahora lo regresa
            evento.setEstado(EstadoEvento.PROGRAMADO);
            eventoService.actualizar(evento);
            notificacionService.enviar(evento.getOrganizador(), "El clima mejoró",
                    "El nuevo pronóstico para " + evento.getTitulo() + " ya no indica riesgo. El evento volvió a PROGRAMADO.");
        }
        return null;
    }

    // RestClient viene en Spring Web: sirve para que nuestro sistema haga peticiones a otro servidor.
    // Se le ponen tiempos maximos de espera para que la pagina no se quede colgada si el microservicio no responde
    private RestClient crearCliente() {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(15));
        return RestClient.builder().requestFactory(fabrica).build();
    }

    // revision automatica

    @Override
    public void revisarClimaDelDia() {
        LocalDate hoy = LocalDate.now();
        if (hoy.equals(ultimaRevision)) {
            return;   // hoy ya se reviso
        }
        ultimaRevision = hoy;

        for (Agenda agenda : agendaService.buscarPresentesYFuturas()) {
            Evento evento = agenda.getEvento();
            if (!Boolean.TRUE.equals(evento.getEsAlAireLibre())
                    || agenda.getFechaInicio().isAfter(hoy.plusDays(DIAS_DE_PRONOSTICO))) {
                continue;   // no es al aire libre o todavia no hay pronostico para esas fechas
            }
            // Si ya se consulto hoy (por ejemplo, con el boton), no se vuelve a pedir
            List<Clima> guardado = buscarPorEvento(evento.getId());
            if (!guardado.isEmpty() && guardado.get(0).getFechaConsulta().toLocalDate().equals(hoy)) {
                continue;
            }
            String error = consultarEvento(evento.getId());
            if (error != null) {
                System.out.println("Revision de clima de " + evento.getTitulo() + ": " + error);
                if (error.contains("microservicio")) {
                    break;   // si el microservicio no responde, no tiene caso seguir con los demas
                }
            }
        }
    }
}
