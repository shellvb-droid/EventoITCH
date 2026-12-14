package flores.eventoitch.repositorio;

import flores.eventoitch.Model.TipoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoUsuarioRepository extends JpaRepository<TipoUsuario, Integer> {

    // El tipo de usuario con ese nombre (por ejemplo "ESTUDIANTE")
    TipoUsuario findByNombre(String nombre);
}
