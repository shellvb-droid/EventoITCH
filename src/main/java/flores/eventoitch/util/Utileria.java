package flores.eventoitch.util;

import flores.eventoitch.Model.Agenda;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

// Metodos de apoyo para guardar y borrar las fotos de los espacios en el disco,
// y para escribir fechas y horarios en los avisos.
// Son static, asi que se usan sin crear objeto: Utileria.guardarArchivo(...)
public class Utileria {

    // Guarda el archivo en la ruta indicada con un nombre unico.
    // Regresa el nombre con el que se guardo, o null si hubo un error.
    public static String guardarArchivo(MultipartFile multiPart, String ruta) {
        // Tomo la extension del archivo original (.jpg, .png...)
        String nombreOriginal = multiPart.getOriginalFilename();
        String extension = "";
        if (nombreOriginal != null && nombreOriginal.contains(".")) {
            extension = nombreOriginal.substring(nombreOriginal.lastIndexOf("."));
        }

        // UUID evita que dos archivos con el mismo nombre se sobrescriban
        String nombreFinal = UUID.randomUUID() + extension;

        // Si la carpeta no existe, se crea (incluyendo las carpetas padre que falten)
        File carpeta = new File(ruta);
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            System.out.println("No se pudo crear la carpeta: " + ruta);
            return null;
        }

        try {
            // transferTo copia el archivo que subio el usuario a la carpeta
            File archivo = new File(ruta + nombreFinal);
            multiPart.transferTo(archivo);
            return nombreFinal;
        } catch (IOException e) {
            System.out.println("Error al guardar el archivo: " + e.getMessage());
            return null;
        }
    }

    // Borra del disco la imagen indicada.
    // Se usa al cambiar la foto de un espacio y al eliminar un espacio.
    // No borra la imagen por defecto "noImagen.jpg" porque la comparten todos los registros sin foto.
    public static void eliminarArchivo(String nombreArchivo, String ruta) {
        if (nombreArchivo == null || nombreArchivo.isBlank() || nombreArchivo.equals("noImagen.jpg")) {
            return;
        }
        // solo nombres de archivo simples: nada de carpetas (/, \) ni "..", asi no se puede borrar
        // un archivo fuera de la carpeta de imagenes aunque alguien cambie el nombre en el formulario
        if (nombreArchivo.contains("/") || nombreArchivo.contains("\\") || nombreArchivo.contains("..")) {
            System.out.println("Nombre de archivo no valido, no se borra: " + nombreArchivo);
            return;
        }

        File archivo = new File(ruta + nombreArchivo);
        if (archivo.exists() && archivo.delete()) {
            System.out.println("Imagen eliminada: " + archivo.getAbsolutePath());
        } else {
            System.out.println("No se pudo eliminar la imagen: " + archivo.getAbsolutePath());
        }
    }

    // Formato para mostrar fechas en los avisos y en las constancias: 10/12/2026
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static String formatoFecha(LocalDate fecha) {
        return fecha.format(FORMATO_FECHA);
    }

    // Nombres de los dias. getDayOfWeek().getValue() regresa 1 para lunes ... 7 para domingo,
    // por eso la posicion 0 esta vacia
    private static final String[] DIAS = {"", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    // "sabado" para el 12/12/2026
    public static String nombreDia(LocalDate fecha) {
        return DIAS[fecha.getDayOfWeek().getValue()];
    }

    // "sabado 12/12/2026"
    public static String formatoFechaConDia(LocalDate fecha) {
        return nombreDia(fecha) + " " + formatoFecha(fecha);
    }

    // Describe con palabras el horario de un evento, para los avisos.
    // Un dia:      "el 10/12/2026, de 10:00 a 14:00"
    // Varios dias: "del 10/12/2026 al 13/12/2026, de 10:00 a 14:00"
    public static String describirHorario(Agenda agenda) {
        String horas = "de " + agenda.getHoraInicio() + " a " + agenda.getHoraFin();
        if (agenda.getFechaInicio().equals(agenda.getFechaFin())) {
            return "el " + formatoFecha(agenda.getFechaInicio()) + ", " + horas;
        }
        // Si entre las fechas hay sabados o domingos que no son dias del evento, se aclara
        String finDeSemana = "";
        long diasCalendario = ChronoUnit.DAYS.between(agenda.getFechaInicio(), agenda.getFechaFin()) + 1;
        if (agenda.getTotalDias() < diasCalendario) {
            finDeSemana = " (sin sábados ni domingos)";
        }
        return "del " + formatoFecha(agenda.getFechaInicio()) + " al " + formatoFecha(agenda.getFechaFin())
                + finDeSemana + ", " + horas;
    }
}
