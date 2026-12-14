package flores.climaservicio.Controller;

import flores.climaservicio.Model.Pronostico;
import flores.climaservicio.service.IPronosticoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

// @RestController (en lugar de @Controller): los metodos no regresan el nombre de una pagina HTML,
// regresan datos que Spring convierte a JSON. Asi otro sistema (EventoITCH) los puede leer.
// Todas sus rutas empiezan con /api/clima
@RestController
@RequestMapping("/api/clima")
public class ClimaController {

    @Autowired
    private IPronosticoService pronosticoService;

    // Pronostico de cada dia de un evento.
    // URL: /api/clima/pronostico?latitud=17.55&longitud=-99.50&fechaInicio=2026-11-25&fechaFin=2026-11-27
    @GetMapping("/pronostico")
    public List<Pronostico> pronostico(@RequestParam("latitud") Double latitud,
                                       @RequestParam("longitud") Double longitud,
                                       @RequestParam("fechaInicio") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaInicio,
                                       @RequestParam("fechaFin") @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fechaFin) {
        List<Pronostico> pronosticos = pronosticoService.consultar(latitud, longitud, fechaInicio, fechaFin);
        System.out.println("Pronostico enviado: " + pronosticos);
        return pronosticos;
    }
}
