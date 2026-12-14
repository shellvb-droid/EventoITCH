package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Clima;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClimaRepository extends JpaRepository<Clima, Integer> {

    // El pronostico de cada dia de un evento, del primer dia al ultimo
    List<Clima> findByEventoIdOrderByFechaPronosticoAsc(Integer idEvento);

    // Cuantos dias del evento tienen alerta (cuenta los pronosticos del evento con alertaRiesgo = true)
    long countByEventoIdAndAlertaRiesgo(Integer idEvento, Boolean alertaRiesgo);
}
