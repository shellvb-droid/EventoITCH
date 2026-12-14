package flores.eventoitch.repositorio;

import flores.eventoitch.Model.ReporteDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

// Renglones de los reportes guardados. Solo se usa save() de JpaRepository:
// los renglones de un reporte se leen con reporte.getDetalles() (relacion One to Many)
public interface ReporteDetalleRepository extends JpaRepository<ReporteDetalle, Integer> {
}
