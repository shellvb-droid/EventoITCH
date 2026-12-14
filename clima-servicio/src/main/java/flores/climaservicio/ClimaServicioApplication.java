package flores.climaservicio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Microservicio de clima de EventoITCH.
// Es un proyecto aparte (corre en el puerto 8082): EventoITCH le pregunta el pronostico de los dias
// de un evento al aire libre, y este microservicio se lo pide a la API externa Open-Meteo
// y decide si hay riesgo (mucha lluvia o mucho viento)
@SpringBootApplication
public class ClimaServicioApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClimaServicioApplication.class, args);
    }
}
