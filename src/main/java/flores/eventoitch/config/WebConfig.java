package flores.eventoitch.config;

import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Las fotos de los espacios se guardan en una carpeta fuera del proyecto.
// Esta clase hace que el navegador las pueda ver con la URL /logos/nombre-de-la-foto.jpg
@Configuration
public class WebConfig implements WebMvcConfigurer {

    // Carpeta de imagenes definida en application.properties
    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /logos/** -> primero la carpeta de imagenes en disco y luego static/imagen (ahi esta noImagen.jpg)
        // toUri() arma la URL file:/// correcta aunque la ruta tenga acentos o espacios
        registry.addResourceHandler("/logos/**")
                .addResourceLocations(Paths.get(rutaImagenes).toUri().toString(), "classpath:/static/imagen/");
    }
}
