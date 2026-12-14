package flores.eventoitch.service;

import flores.eventoitch.Model.Constancia;

import java.util.List;

// Constancias en PDF; lo implementa ConstanciaServiceJPA
public interface IConstanciaService {

    // Todas, de la mas nueva a la mas vieja
    List<Constancia> buscarTodas();

    Constancia buscarPorId(Integer id);

    List<Constancia> buscarPorParticipante(Integer idUsuario);

    List<Constancia> buscarPorEvento(Integer idEvento);

    // Revisa si ya se pueden generar las constancias de un evento.
    // Regresa null si si se puede, o el texto de por que no
    String revisarSiSePuedenGenerar(Integer idEvento);

    // Genera las constancias que falten de un evento FINALIZADO: solo para los inscritos
    // que llegaron al porcentaje de asistencia del evento. Regresa las constancias nuevas que se generaron
    List<Constancia> generarConstanciasDeEvento(Integer idEvento);

    // Bytes del PDF de una constancia (si el archivo no esta en la carpeta, se vuelve a generar)
    byte[] obtenerPdf(Constancia constancia);

    // ---- Busquedas ----
    List<Constancia> buscarPorFolio(String folio);

    List<Constancia> buscarPorNombreParticipante(String nombre);

    List<Constancia> buscarPorNombreEvento(String titulo);
}
