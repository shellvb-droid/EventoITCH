package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Autenticacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutenticacionRepository extends JpaRepository<Autenticacion, Integer> {

    // La cuenta de acceso con ese username
    // (para saber quien inicio sesion y para no repetir usernames)
    Autenticacion findByUsername(String username);

    // La cuenta de acceso de un usuario (por el id del usuario)
    Autenticacion findByUsuarioId(Integer idUsuario);
}
