package flores.climaservicio.service;

import flores.climaservicio.Model.Pronostico;
import flores.climaservicio.Model.RespuestaOpenMeteo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedList;
import java.util.List;

@Service
public class PronosticoServiceOpenMeteo implements IPronosticoService {

    // Open-Meteo da pronostico de hoy y 15 dias mas (16 en total)
    private static final int DIAS_DE_PRONOSTICO = 15;

    // Datos de application.properties
    @Value("${clima.api.url}")
    private String urlApi;

    @Value("${clima.umbral.lluvia}")
    private Integer umbralLluvia;

    @Value("${clima.umbral.viento}")
    private Double umbralViento;

    @Override
    public List<Pronostico> consultar(Double latitud, Double longitud, LocalDate fechaInicio, LocalDate fechaFin) {
        List<Pronostico> pronosticos = new LinkedList<Pronostico>();

        // 1) Solo se pueden pedir dias de hoy en adelante y hasta 15 dias despues
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(DIAS_DE_PRONOSTICO);
        LocalDate desde = fechaInicio.isBefore(hoy) ? hoy : fechaInicio;
        LocalDate hasta = fechaFin.isAfter(limite) ? limite : fechaFin;
        if (desde.isAfter(hasta)) {
            return pronosticos;   // lista vacia: todavia no hay pronostico para esas fechas
        }

        // 2) Se arma la URL de Open-Meteo con lo que necesitamos de cada dia:
        //    temperatura maxima, probabilidad de lluvia, viento maximo y el codigo del clima
        String url = urlApi + "?latitude=" + latitud + "&longitude=" + longitud
                + "&daily=temperature_2m_max,precipitation_probability_max,wind_speed_10m_max,weather_code"
                + "&timezone=America/Mexico_City&start_date=" + desde + "&end_date=" + hasta;

        // 3) RestClient hace la peticion GET y convierte el JSON en un objeto RespuestaOpenMeteo
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(5));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        RestClient cliente = RestClient.builder().requestFactory(fabrica).build();
        RespuestaOpenMeteo respuesta = cliente.get().uri(url).retrieve().body(RespuestaOpenMeteo.class);
        System.out.println("Consulta a Open-Meteo: " + url);

        // 4) Se arma un Pronostico por cada dia (la posicion i de cada lista es el dia i)
        RespuestaOpenMeteo.DatosDiarios diario = respuesta.getDaily();
        for (int i = 0; i < diario.getTime().size(); i++) {
            Pronostico pronostico = new Pronostico();
            pronostico.setFecha(diario.getTime().get(i));
            pronostico.setTemperatura(diario.getTemperature_2m_max().get(i));
            // a veces Open-Meteo no trae la probabilidad de lluvia de un dia (llega null): se toma como 0
            Integer lluvia = diario.getPrecipitation_probability_max().get(i);
            pronostico.setProbabilidadLluvia(lluvia != null ? lluvia : 0);
            Double viento = diario.getWind_speed_10m_max().get(i);
            pronostico.setVelocidadViento(viento != null ? viento : 0.0);
            pronostico.setCondicionClimatica(describirCodigo(diario.getWeather_code().get(i)));

            // 5) Hay riesgo si la lluvia o el viento llegan al limite (application.properties)
            pronostico.setAlertaRiesgo(pronostico.getProbabilidadLluvia() >= umbralLluvia
                    || pronostico.getVelocidadViento() >= umbralViento);
            pronosticos.add(pronostico);
        }
        return pronosticos;
    }

    // Open-Meteo regresa el clima como un numero (codigo WMO). Aqui se pasa a palabras
    private String describirCodigo(Integer codigo) {
        if (codigo == null) {
            return "Sin dato";
        }
        if (codigo == 0) {
            return "Despejado";
        }
        if (codigo <= 3) {
            return "Parcialmente nublado";
        }
        if (codigo == 45 || codigo == 48) {
            return "Niebla";
        }
        if (codigo >= 51 && codigo <= 57) {
            return "Llovizna";
        }
        if (codigo >= 61 && codigo <= 67) {
            return "Lluvia";
        }
        if (codigo >= 71 && codigo <= 77) {
            return "Nieve";
        }
        if (codigo >= 80 && codigo <= 82) {
            return "Chubascos";
        }
        if (codigo >= 95) {
            return "Tormenta eléctrica";
        }
        return "Variable";
    }
}
