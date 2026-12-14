package flores.eventoitch.service;

import flores.eventoitch.Model.CodigoQR;
import flores.eventoitch.Model.Inscripcion;

import java.time.LocalDate;
import java.util.List;

// Codigos QR de acceso (uno por dia); lo implementa CodigoQRServiceJPA
public interface ICodigoQRService {

    // Regresa los QR de una inscripcion, uno por cada dia del evento.
    // Si el QR de algun dia todavia no existe, lo genera en ese momento
    List<CodigoQR> obtenerCodigosDeInscripcion(Inscripcion inscripcion);

    // El QR que se escaneo (o null si el codigo no existe)
    CodigoQR buscarPorCodigo(String codigoHash);

    // El QR de una inscripcion para un dia (o null)
    CodigoQR buscarPorInscripcionYDia(Integer idInscripcion, LocalDate dia);

    void guardar(CodigoQR codigoQR);

    // qr del evento
    // Un solo QR por evento y por dia: el organizador lo proyecta en la entrada y cada participante
    // lo escanea con su celular (con su sesion iniciada) para registrar su asistencia

    // Codigo del QR del evento para ese dia
    String codigoDelEvento(Integer idEvento, LocalDate dia);

    // Imagen (Base64) del QR del evento para ese dia. Dentro va la URL /asistencia/registrarme/{idEvento}/{codigo}
    String imagenQRDelEvento(Integer idEvento, LocalDate dia);

    // direccion del sistema que va dentro de los QR
    String direccionBase();
}
