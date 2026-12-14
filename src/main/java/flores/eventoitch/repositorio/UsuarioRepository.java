package flores.eventoitch.repositorio;

import flores.eventoitch.Model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    // "TipoUsuarioNombre" = entra al atributo tipoUsuario y de ahi a su nombre
    // Para llenar el select de organizadores en el formulario de Eventos
    List<Usuario> findByTipoUsuarioNombreAndEstatus(String nombreTipo, Integer estatus);

    // Igual, pero con varios tipos a la vez ("In") y ordenados por nombre
    // Para la lista de participantes (estudiantes, docentes e invitados activos)
    List<Usuario> findByTipoUsuarioNombreInAndEstatusOrderByNombreAsc(List<String> nombresTipo, Integer estatus);

    // El usuario con ese numero de control (para no repetir numeros de control y para reactivar)
    Usuario findByNumeroControl(String numeroControl);

    // Buscador de participantes: el texto se busca en el nombre, en los apellidos O en el numero de control
    // (se manda el mismo texto en los tres parametros; el servicio despues deja solo a los participantes activos)
    List<Usuario> findByNombreContainingOrApellidosContainingOrNumeroControlContainingOrderByNombreAsc(
            String nombre, String apellidos, String numeroControl);
}
