package flores.eventoitch.service;

import flores.eventoitch.Model.Reporte;
import flores.eventoitch.Model.TipoReporte;
import flores.eventoitch.Model.Usuario;

import java.time.LocalDate;
import java.util.List;

// reportes con metricas de asistencia y participacion; lo implementa ReporteServiceJPA
public interface IReporteService {

    // Reportes guardados que puede ver el usuario: el administrador todos, el organizador los que el guardo
    List<Reporte> buscarReportesDe(Usuario usuario);

    Reporte buscarPorId(Integer id);

    // Arma el reporte con los eventos que tienen algun dia entre "desde" y "hasta" y que cumplen los filtros
    // (titulo del evento, categoria y organizador; los vacios no filtran). no lo guarda: es lo que se ve
    // en pantalla al buscar y lo que sale en el PDF. El organizador solo incluye sus eventos; el administrador, todos
    Reporte generar(TipoReporte tipo, LocalDate desde, LocalDate hasta,
                    String evento, String categoria, String organizador, Usuario usuario);

    // Guarda un reporte ya armado y sus renglones (boton "Guardar reporte")
    void guardar(Reporte reporte);
}
