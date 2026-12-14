package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.EstadoEspacio;
import flores.eventoitch.Model.Espacio;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.repositorio.EspacioRepository;
import flores.eventoitch.repositorio.EventoRepository;
import flores.eventoitch.service.IEspacioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class EspacioServiceJPA implements IEspacioService {

    @Autowired
    private EspacioRepository repoEspacio;

    // Usamos el repositorio de eventos (no el servicio) para evitar un "ciclo":
    // EventoServiceJPA ya usa a IEspacioService, y si cada uno necesitara al otro
    // Spring no podria crearlos
    @Autowired
    private EventoRepository repoEvento;

    @Override
    public List<Espacio> buscarTodosEspacios() {
        return repoEspacio.findByEstatus(1);
    }

    @Override
    public List<Espacio> buscarEspaciosDisponibles() {
        // Solo los que estan activos y no estan en MANTENIMIENTO
        return repoEspacio.findByEstatusAndEstado(1, EstadoEspacio.DISPONIBLE);
    }

    @Override
    public Espacio buscarEspacioPorId(Integer id) {
        Optional<Espacio> optional = repoEspacio.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public Espacio buscarEspacioActivoPorId(Integer id) {
        return repoEspacio.findByIdAndEstatus(id, 1);
    }

    @Override
    public List<Espacio> buscarEspaciosPorNombre(String nombre) {
        // trim(): "cancha " tambien encuentra "Cancha"
        return repoEspacio.findByNombreContainingAndEstatus(nombre.trim(), 1);
    }

    @Override
    public String guardarEspacio(Espacio espacio) {
        Espacio existente = repoEspacio.findByNombre(espacio.getNombre());

        if (existente != null) {
            if (existente.getEstatus() == 1) {
                return "Ya existe un espacio con el nombre: " + espacio.getNombre();
            }
            // Existe pero esta eliminado (estatus 0): se reactiva con los datos nuevos
            espacio.setId(existente.getId());
        }

        espacio.setEstatus(1);
        repoEspacio.save(espacio);
        return null;
    }

    @Override
    public String actualizarEspacio(Espacio espacio) {
        // El nombre no puede ser el de otro espacio
        Espacio otro = repoEspacio.findByNombre(espacio.getNombre());
        if (otro != null && !otro.getId().equals(espacio.getId())) {
            return "Ya existe otro espacio con el nombre: " + espacio.getNombre();
        }

        // La capacidad no puede quedar menor que el cupo de algun evento de este espacio
        List<Evento> eventos = repoEvento.findByEspacioId(espacio.getId());
        for (Evento evento : eventos) {
            if (evento.getCupoMaximo() > espacio.getCapacidad()) {
                return "No se puede bajar la capacidad a " + espacio.getCapacidad()
                        + ": el evento " + evento.getTitulo() + " tiene un cupo de " + evento.getCupoMaximo()
                        + ". Primero baja su cupo o cambialo de espacio";
            }
        }

        repoEspacio.save(espacio);

        // Los eventos guardan una copia de "al aire libre" de su espacio:
        // si aqui se cambio, se actualiza tambien en sus eventos
        for (Evento evento : eventos) {
            evento.setEsAlAireLibre(espacio.getEsAlAireLibre());
        }
        repoEvento.saveAll(eventos);
        return null;
    }

    @Override
    public boolean eliminarEspacio(Integer id) {
        // Si algun evento usa este espacio no se elimina
        if (!repoEvento.findByEspacioId(id).isEmpty()) {
            return false;
        }
        // Borrado logico: estatus 0
        Espacio espacio = buscarEspacioPorId(id);
        if (espacio != null) {
            espacio.setEstatus(0);
            // Su foto se borra del disco (lo hace el controlador), asi que el registro
            // regresa a la imagen por defecto para no apuntar a un archivo que ya no existe.
            // Si despues se reactiva, se le puede subir una foto nueva
            espacio.setFotoLugar("noImagen.jpg");
            repoEspacio.save(espacio);
        }
        return true;
    }
}
