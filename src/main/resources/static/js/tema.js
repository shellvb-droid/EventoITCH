// tema de colores de la pagina (los 6 temas de static/css/temas)
// se carga al inicio del menu para poner la clase del tema en <html> antes de que se vea la pagina.
// la eleccion se guarda en el navegador (localStorage); "auto" sigue el modo claro u oscuro del sistema
(function () {
    var TEMAS = ['light', 'light-medium-contrast', 'light-high-contrast',
                 'dark', 'dark-medium-contrast', 'dark-high-contrast'];
    var CLAVE = 'eventoitch-tema';
    var sistemaOscuro = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;

    function temaGuardado() {
        try {
            return localStorage.getItem(CLAVE) || 'auto';
        } catch (e) {
            return 'auto';
        }
    }

    // "auto" se convierte en light o dark segun el sistema
    function temaReal(tema) {
        if (TEMAS.indexOf(tema) >= 0) {
            return tema;
        }
        return sistemaOscuro && sistemaOscuro.matches ? 'dark' : 'light';
    }

    function aplicar(tema) {
        var real = temaReal(tema);
        var html = document.documentElement;
        TEMAS.forEach(function (t) { html.classList.remove(t); });
        html.classList.add(real);
        // bootstrap tambien tiene modo oscuro: asi sus formularios y tablas cambian junto con el tema
        html.setAttribute('data-bs-theme', real.indexOf('dark') === 0 ? 'dark' : 'light');
        marcarOpcion(tema);
        document.dispatchEvent(new CustomEvent('temacambiado', { detail: real }));
    }

    // palomita en la opcion elegida del menu de temas
    function marcarOpcion(tema) {
        var opciones = document.querySelectorAll('[data-tema]');
        for (var i = 0; i < opciones.length; i++) {
            var elegida = opciones[i].getAttribute('data-tema') === tema;
            opciones[i].classList.toggle('active', elegida);
            opciones[i].setAttribute('aria-current', elegida ? 'true' : 'false');
        }
    }

    // resalta en el menu la seccion de la pagina actual
    function marcarSeccion() {
        var ruta = window.location.pathname;
        var enlaces = document.querySelectorAll('.barra-itch .dropdown-item[href], .barra-itch .nav-link[href]');
        for (var i = 0; i < enlaces.length; i++) {
            var destino = enlaces[i].getAttribute('href');
            if (!destino || destino === '#' || destino.length < 2) {
                continue;
            }
            if (ruta === destino || ruta.indexOf(destino + '/') === 0) {
                enlaces[i].classList.add('active');
                var grupo = enlaces[i].closest('.dropdown');
                if (grupo) {
                    grupo.querySelector('.nav-link').classList.add('active');
                }
            }
        }
    }

    // color de una variable del tema, por ejemplo colorTema('primary'); lo usan las graficas
    window.colorTema = function (nombre) {
        return getComputedStyle(document.documentElement).getPropertyValue('--md-sys-color-' + nombre).trim();
    };

    window.cambiarTema = function (tema) {
        try {
            localStorage.setItem(CLAVE, tema);
        } catch (e) {
            // si el navegador no deja guardar, el tema solo dura en esta pagina
        }
        aplicar(tema);
    };

    aplicar(temaGuardado());

    if (sistemaOscuro && sistemaOscuro.addEventListener) {
        sistemaOscuro.addEventListener('change', function () {
            if (temaGuardado() === 'auto') {
                aplicar('auto');
            }
        });
    }

    document.addEventListener('click', function (e) {
        var opcion = e.target.closest ? e.target.closest('[data-tema]') : null;
        if (opcion) {
            e.preventDefault();
            window.cambiarTema(opcion.getAttribute('data-tema'));
        }
    });

    document.addEventListener('DOMContentLoaded', function () {
        marcarOpcion(temaGuardado());
        marcarSeccion();
    });
})();
