package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.CodigoQR;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.repositorio.CodigoQRRepository;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.ICodigoQRService;
import flores.eventoitch.util.GeneradorQR;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;

@Service
public class CodigoQRServiceJPA implements ICodigoQRService {

    @Autowired
    private CodigoQRRepository repoCodigoQR;

    @Autowired
    private IAgendaService agendaService;

    // Direccion del sistema (application.properties). Va dentro del QR para que,
    // al escanearlo con la camara del celular, se abra la pagina que registra la asistencia
    // Si se deja vacia se usa la IP de la red local de esta computadora
    @Value("${eventoitch.url.base:}")
    private String urlBase;

    @Value("${server.port:8080}")
    private String puerto;

    // Clave secreta para armar el codigo del QR de cada evento (application.properties)
    @Value("${eventoitch.qr.clave}")
    private String claveQR;

    @Override
    public List<CodigoQR> obtenerCodigosDeInscripcion(Inscripcion inscripcion) {
        List<CodigoQR> codigos = new LinkedList<CodigoQR>();

        // Solo quien tiene lugar (INSCRITO) recibe codigos QR
        if (inscripcion.getEstado() != EstadoInscripcion.INSCRITO) {
            return codigos;
        }
        Agenda agenda = agendaService.buscarAgendaDeEvento(inscripcion.getEvento().getId());
        if (agenda == null) {
            return codigos;
        }

        // Recorro los dias del evento, del primero al ultimo
        // (los sabados y domingos que no son dias del evento no tienen QR)
        for (LocalDate dia : agenda.getDiasDelEvento()) {
            CodigoQR codigo = repoCodigoQR.findByInscripcionIdAndFechaValida(inscripcion.getId(), dia);
            LocalDateTime vence = LocalDateTime.of(dia, agenda.getHoraFin());

            if (codigo == null) {
                // Ese dia todavia no tiene QR: lo genero
                codigo = new CodigoQR();
                codigo.setInscripcion(inscripcion);
                codigo.setFechaValida(dia);
                codigo.setCodigoHash(GeneradorQR.generarCodigoHash(inscripcion.getId(), dia.toString()));
                // Dentro del QR va la URL completa, por ejemplo http://localhost:8080/asistencia/validar/3fa9...
                codigo.setQrImagenBase64(GeneradorQR.generarImagenBase64(
                        direccionBase() + "/asistencia/validar/" + codigo.getCodigoHash()));
                codigo.setFechaGeneracion(LocalDateTime.now());
                codigo.setFechaExpiracion(vence);
                codigo.setFueUsado(false);
                repoCodigoQR.save(codigo);
                System.out.println("QR generado: " + codigo);
            } else {
                // El QR ya existia. Se vuelve a dibujar con la direccion actual:
                // si cambio la IP de la computadora, la imagen nueva ya lleva la IP nueva
                // (el codigo cifrado no cambia, solo la direccion que va dentro de la imagen)
                String imagen = GeneradorQR.generarImagenBase64(direccionBase() + "/asistencia/validar/" + codigo.getCodigoHash());
                boolean cambio = false;
                if (imagen != null && !imagen.equals(codigo.getQrImagenBase64())) {
                    codigo.setQrImagenBase64(imagen);
                    cambio = true;
                }
                // Si cambiaron la hora de fin en la agenda, el QR vence a la hora nueva
                if (!vence.equals(codigo.getFechaExpiracion())) {
                    codigo.setFechaExpiracion(vence);
                    cambio = true;
                }
                if (cambio) {
                    repoCodigoQR.save(codigo);
                }
            }
            codigos.add(codigo);
        }
        return codigos;
    }

    @Override
    public CodigoQR buscarPorCodigo(String codigoHash) {
        return repoCodigoQR.findByCodigoHash(codigoHash.trim());
    }

    @Override
    public CodigoQR buscarPorInscripcionYDia(Integer idInscripcion, LocalDate dia) {
        return repoCodigoQR.findByInscripcionIdAndFechaValida(idInscripcion, dia);
    }

    @Override
    public void guardar(CodigoQR codigoQR) {
        repoCodigoQR.save(codigoQR);
    }

    @Override
    public String codigoDelEvento(Integer idEvento, LocalDate dia) {
        return GeneradorQR.generarCodigoDelEvento(idEvento, dia.toString(), claveQR);
    }

    @Override
    public String imagenQRDelEvento(Integer idEvento, LocalDate dia) {
        return GeneradorQR.generarImagenBase64(direccionBase() + "/asistencia/registrarme/" + idEvento + "/"
                + codigoDelEvento(idEvento, dia));
    }

    // http://IP:puerto del sistema, sin la diagonal del final
    @Override
    public String direccionBase() {
        if (urlBase == null || urlBase.isBlank()) {
            return "http://" + GeneradorQR.obtenerIpLocal() + ":" + puerto;
        }
        String base = urlBase.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }
}
