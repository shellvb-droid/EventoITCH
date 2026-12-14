package flores.eventoitch.Controller;

import flores.eventoitch.Model.Categoria;
import flores.eventoitch.service.ICategoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedList;
import java.util.List;

// Controlador del modulo de Categorias: recibe las peticiones del navegador,
// le pide los datos al servicio y elige que vista mostrar.
// Todas sus rutas empiezan con /categoria
@Controller
@RequestMapping("/categoria")
public class CategoriaController {

    // Spring me da la implementacion (CategoriaServiceJPA); aqui solo uso la interfaz
    @Autowired
    private ICategoriaService categoriaService;

    // listar
    // URL: /categoria/listarcategoria
    @GetMapping("/listarcategoria")
    public String listar(Model model) {
        model.addAttribute("listaCategoria", categoriaService.buscarTodasCategoria());
        return "categoria/listarCategoria";
    }

    // crear
    // URL: /categoria/crearcategoria -> muestra el formulario vacio
    @GetMapping("/crearcategoria")
    public String mostrarFormularioCrear(Model model) {
        Categoria categoria = new Categoria();
        model.addAttribute("categoria", categoria);
        return "categoria/formCategoria";
    }

    // Recibe el formulario de crear y de editar (es el mismo formulario)
    // id vacio = categoria nueva | id con valor (campo oculto) = se esta editando
    @PostMapping("/guardarcategoria")
    public String guardar(Categoria categoria, BindingResult result, Model model,
                          RedirectAttributes attributes) {
        if (result.hasErrors()) {
            for (ObjectError error : result.getAllErrors()) {
                System.out.println("Ocurrio un error: " + error.getDefaultMessage());
            }
            return "categoria/formCategoria";
        }

        // trim() quita los espacios del inicio y del final,
        // asi "Arte " y "Arte" cuentan como el mismo nombre al buscar repetidos
        if (categoria.getNombre() == null || categoria.getNombre().isBlank()) {
            model.addAttribute("error", "El nombre es obligatorio");
            return "categoria/formCategoria";
        }
        categoria.setNombre(categoria.getNombre().trim());

        if (categoria.getId() == null) {
            // categoria nueva (o reactivacion si ya existia eliminada)
            if (!categoriaService.guardarCategoria(categoria)) {
                model.addAttribute("error", "Ya existe una categoria con el nombre: " + categoria.getNombre());
                return "categoria/formCategoria";
            }
            attributes.addFlashAttribute("msg", "Categoria guardada correctamente");
        } else {
            // editar: el nombre no puede ser el de otra categoria
            if (!categoriaService.actualizarCategoria(categoria)) {
                model.addAttribute("error", "Ya existe otra categoria con el nombre: " + categoria.getNombre());
                return "categoria/formCategoria";
            }
            attributes.addFlashAttribute("msg", "Categoria actualizada correctamente");
        }

        // redirect: despues de guardar se regresa a la lista, y el mensaje flash
        // se muestra una sola vez
        System.out.println("Categoria guardada: " + categoria);
        return "redirect:/categoria/listarcategoria";
    }

    // editar
    // URL: /categoria/editarcategoria/3
    @GetMapping("/editarcategoria/{id}")
    public String mostrarFormularioEditar(@PathVariable("id") Integer id, Model model) {
        Categoria categoria = categoriaService.buscarCategoriaActivaPorId(id);
        // Si no existe o esta eliminada, regresamos a la lista
        if (categoria == null) {
            return "redirect:/categoria/listarcategoria";
        }
        model.addAttribute("categoria", categoria);
        // se reutiliza el mismo formulario de alta, ya con los datos cargados
        return "categoria/formCategoria";
    }

    // eliminar (borrado logico)
    // URL: /categoria/eliminarcategoria?id=3
    @GetMapping("/eliminarcategoria")
    public String eliminar(@RequestParam("id") Integer id, RedirectAttributes attributes) {
        if (categoriaService.eliminarCategoria(id)) {
            System.out.println("Categoria eliminada (estatus 0): " + id);
            attributes.addFlashAttribute("msg", "Categoria eliminada correctamente");
        } else {
            attributes.addFlashAttribute("error", "No se puede eliminar la categoria porque tiene eventos asignados");
        }
        return "redirect:/categoria/listarcategoria";
    }

    // busquedas
    // Las dos busquedas reutilizan la misma pagina de la lista,
    // solo cambia que lista le mandamos

    // URL: /categoria/buscarporid?id=3
    @GetMapping("/buscarporid")
    public String buscarPorId(@RequestParam("id") Integer id, Model model) {
        // La busqueda por id regresa una categoria (o null), pero la pagina
        // espera una lista, asi que la metemos en una lista
        List<Categoria> lista = new LinkedList<Categoria>();
        Categoria categoria = categoriaService.buscarCategoriaActivaPorId(id);
        if (categoria != null) {
            lista.add(categoria);
        }
        model.addAttribute("listaCategoria", lista);
        model.addAttribute("busqueda", "ID = " + id);
        return "categoria/listarCategoria";
    }

    // URL: /categoria/buscarpornombre?nombre=dep
    @GetMapping("/buscarpornombre")
    public String buscarPorNombre(@RequestParam("nombre") String nombre, Model model) {
        model.addAttribute("listaCategoria", categoriaService.buscarCategoriasPorNombre(nombre));
        model.addAttribute("busqueda", "nombre contiene \"" + nombre + "\"");
        return "categoria/listarCategoria";
    }
}
