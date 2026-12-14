package flores.eventoitch.util;

import java.util.LinkedList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

// Una pagina de una lista larga: en vez de mandar a la vista los 1,800 registros,
// se mandan solo los de la pagina que se esta viendo (25 por pagina).
// Tambien arma los enlaces de "anterior / 1 2 3 / siguiente" conservando la busqueda que se hizo.
// En la vista se usa con el fragmento fragments/paginacion.html
public class Pagina<T> {

    public static final int TAMANO = 25;

    private List<T> elementos;
    private int numero;            // pagina actual, empieza en 0
    private int totalPaginas;
    private int totalElementos;
    private String enlaceBase;     // direccion de la pagina actual sin el parametro "pagina"
    private String ancla = "";     // para que el navegador baje directo a la tabla (#registros)

    // lista = todos los registros ya filtrados; numero = la pagina que se pidio (?pagina=2)
    public static <T> Pagina<T> de(List<T> lista, int numero, HttpServletRequest request) {
        Pagina<T> pagina = new Pagina<T>();
        pagina.totalElementos = lista.size();
        pagina.totalPaginas = Math.max(1, (lista.size() + TAMANO - 1) / TAMANO);
        // si piden una pagina que no existe, se muestra la primera o la ultima
        pagina.numero = Math.min(Math.max(numero, 0), pagina.totalPaginas - 1);
        int desde = pagina.numero * TAMANO;
        int hasta = Math.min(desde + TAMANO, lista.size());
        // new LinkedList copia solo esos registros; subList sola dependeria de la lista completa
        pagina.elementos = new LinkedList<T>(lista.subList(desde, hasta));
        pagina.enlaceBase = armarEnlaceBase(request);
        return pagina;
    }

    // Por ejemplo /inscripcion/buscarporevento?nombre=taller&pagina=3 -> /inscripcion/buscarporevento?nombre=taller&pagina=
    private static String armarEnlaceBase(HttpServletRequest request) {
        String consulta = request.getQueryString();
        String resto = "";
        if (consulta != null) {
            // se quita el "pagina=..." que ya traia la direccion, para no repetirlo
            resto = consulta.replaceAll("(^|&)pagina=[^&]*", "").replaceAll("^&", "");
        }
        return request.getRequestURI() + "?" + (resto.isEmpty() ? "" : resto + "&") + "pagina=";
    }

    // enlace a otra pagina (numero empieza en 0)
    public String enlace(int otraPagina) {
        return enlaceBase + otraPagina + ancla;
    }

    // id del elemento de la pagina al que se baja al cambiar de pagina, por ejemplo "registros"
    public Pagina<T> conAncla(String id) {
        this.ancla = "#" + id;
        return this;
    }

    // Numeros de pagina que se muestran: la actual y hasta dos de cada lado (1 ... 4 5 6 7 8 ... 72)
    public List<Integer> getNumerosVisibles() {
        List<Integer> numeros = new LinkedList<Integer>();
        int desde = Math.max(0, numero - 2);
        int hasta = Math.min(totalPaginas - 1, numero + 2);
        for (int i = desde; i <= hasta; i++) {
            numeros.add(i);
        }
        return numeros;
    }

    // "Mostrando 26 a 50 de 1798"
    public int getPrimero() {
        return totalElementos == 0 ? 0 : numero * TAMANO + 1;
    }

    public int getUltimo() {
        return numero * TAMANO + elementos.size();
    }

    public boolean isPrimera() {
        return numero == 0;
    }

    public boolean isUltima() {
        return numero >= totalPaginas - 1;
    }

    // getters

    public List<T> getElementos() {
        return elementos;
    }

    public int getNumero() {
        return numero;
    }

    public int getTotalPaginas() {
        return totalPaginas;
    }

    public int getTotalElementos() {
        return totalElementos;
    }
}
