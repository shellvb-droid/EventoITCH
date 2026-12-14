package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Categoria;
import flores.eventoitch.repositorio.CategoriaRepository;
import flores.eventoitch.repositorio.EventoRepository;
import flores.eventoitch.service.ICategoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// @Service: Spring crea esta clase y la inyecta donde se pida un ICategoriaService
@Service
public class CategoriaServiceJPA implements ICategoriaService {

    @Autowired
    private CategoriaRepository repoCategoria;

    // Para revisar si algun evento usa la categoria antes de eliminarla
    @Autowired
    private EventoRepository repoEvento;

    @Override
    public List<Categoria> buscarTodasCategoria() {
        // Solo las activas (estatus 1)
        return repoCategoria.findByEstatus(1);
    }

    @Override
    public Categoria buscarCategoriaPorId(Integer id) {
        // findById regresa un Optional: puede traer la categoria o venir vacio
        Optional<Categoria> optional = repoCategoria.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public Categoria buscarCategoriaActivaPorId(Integer id) {
        // Regresa null si no existe o si esta eliminada (estatus 0)
        return repoCategoria.findByIdAndEstatus(id, 1);
    }

    @Override
    public List<Categoria> buscarCategoriasPorNombre(String nombre) {
        // trim(): "arte " tambien encuentra "Arte"
        return repoCategoria.findByNombreContainingAndEstatus(nombre.trim(), 1);
    }

    @Override
    public boolean guardarCategoria(Categoria categoria) {
        Categoria existente = repoCategoria.findByNombre(categoria.getNombre());

        if (existente != null) {
            if (existente.getEstatus() == 1) {
                // Ya existe y esta activa: no se permite registrar otra igual
                return false;
            }
            // Existe pero esta eliminada (estatus 0): le pongo su mismo id
            // para que save() haga UPDATE y la reactive con los datos nuevos
            categoria.setId(existente.getId());
        }

        categoria.setEstatus(1);
        repoCategoria.save(categoria);
        return true;
    }

    @Override
    public boolean actualizarCategoria(Categoria categoria) {
        // Buscamos si alguna categoria ya usa el nombre que se escribio
        Categoria otra = repoCategoria.findByNombre(categoria.getNombre());

        // Si existe y no es la misma que estamos editando (ids distintos),
        // no dejamos guardar porque quedarian dos categorias con el mismo nombre
        if (otra != null && !otra.getId().equals(categoria.getId())) {
            return false;
        }

        // El objeto trae id, por lo tanto save() hace UPDATE
        repoCategoria.save(categoria);
        return true;
    }

    @Override
    public boolean eliminarCategoria(Integer id) {
        // Si algun evento usa esta categoria no se elimina,
        // si no, esos eventos quedarian apuntando a una categoria eliminada
        if (!repoEvento.findByCategoriaId(id).isEmpty()) {
            return false;
        }
        // Borrado logico: no se borra el registro, solo se marca con estatus 0
        Categoria categoria = buscarCategoriaPorId(id);
        if (categoria != null) {
            categoria.setEstatus(0);
            repoCategoria.save(categoria);
        }
        return true;
    }
}
