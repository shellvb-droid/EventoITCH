package flores.eventoitch.repositorio;

import flores.eventoitch.Model.CodigoQR;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CodigoQRRepository extends JpaRepository<CodigoQR, Integer> {

    // Busca el QR que se escaneo por su codigo
    CodigoQR findByCodigoHash(String codigoHash);

    // El QR de una inscripcion para un dia (o null si todavia no se genera)
    CodigoQR findByInscripcionIdAndFechaValida(Integer idInscripcion, LocalDate fechaValida);

    // Todos los QR de una inscripcion, del primer dia al ultimo
    List<CodigoQR> findByInscripcionIdOrderByFechaValidaAsc(Integer idInscripcion);
}
