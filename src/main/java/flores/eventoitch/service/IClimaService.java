package flores.eventoitch.service;

import flores.eventoitch.Model.Clima;

import java.util.List;

// clima de los eventos al aire libre; lo implementa ClimaServiceJPA.
// Los datos los pide al microservicio de clima (proyecto clima-servicio)
public interface IClimaService {

    // El pronostico guardado de cada dia de un evento, del primer dia al ultimo
    List<Clima> buscarPorEvento(Integer idEvento);

    // true si algun dia del evento tiene alerta de riesgo
    boolean tieneAlerta(Integer idEvento);

    // Le pide al microservicio el pronostico de los dias del evento y lo guarda.
    // Si hay riesgo, el evento pasa a EN_RIESGO y se avisa al organizador.
    // Regresa null si todo bien, o el texto del error (por ejemplo, si el microservicio esta apagado)
    String consultarEvento(Integer idEvento);

    // Revision automatica: una vez al dia consulta el clima de los eventos al aire libre
    // de los proximos 16 dias (lo llama RevisionAdvice)
    void revisarClimaDelDia();
}
