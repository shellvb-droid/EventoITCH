package flores.eventoitch.util;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Constancia;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Reporte;
import flores.eventoitch.Model.ReporteDetalle;
import flores.eventoitch.Model.Usuario;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

// Genera con OpenPDF la constancia de participacion de un evento y los reportes.
// El PDF se arma en memoria (ByteArrayOutputStream) y se regresa como arreglo de bytes;
// el servicio de constancias es el que lo guarda en la carpeta de PDF.
public class GeneradorPdf {

    // Nombre de la unica plantilla que hay por ahora (se guarda en la constancia)
    public static final String PLANTILLA = "Constancia de participacion v1";

    // Azul del Tecnologico y un gris para los textos secundarios
    private static final Color AZUL = new Color(27, 57, 106);
    private static final Color GRIS = new Color(90, 90, 90);

    private static final Font INSTITUCION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, Font.NORMAL, AZUL);
    private static final Font PLANTEL = FontFactory.getFont(FontFactory.HELVETICA, 13, Font.NORMAL, AZUL);
    private static final Font TEXTO = FontFactory.getFont(FontFactory.HELVETICA, 12, Font.NORMAL, Color.BLACK);
    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 32, Font.NORMAL, AZUL);
    private static final Font NOMBRE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, Font.NORMAL, Color.BLACK);
    private static final Font DATO = FontFactory.getFont(FontFactory.HELVETICA, 10, Font.NORMAL, GRIS);
    private static final Font FIRMA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Font.NORMAL, Color.BLACK);
    private static final Font PIE = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Font.NORMAL, GRIS);

    // Fechas con el nombre del mes en espanol: "13 de noviembre de 2026"
    private static final Locale ESPANOL = Locale.of("es", "MX");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ESPANOL);

    public static byte[] generarConstancia(Constancia constancia, Agenda agenda, long diasAsistidos) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Usuario participante = constancia.getEstudiante();
        Evento evento = constancia.getEvento();

        // 1. Se crea el documento: hoja tamano carta acostada (rotate) y margenes de 50 puntos
        Document documento = new Document(PageSize.LETTER.rotate(), 50, 50, 40, 40);

        // 2. PdfWriter conecta el documento con la salida donde se escriben los bytes del PDF
        PdfWriter escritor = PdfWriter.getInstance(documento, salida);
        documento.addTitle("Constancia " + constancia.getFolioUnico());
        documento.addAuthor("EventoITCH");

        // 3. Se abre el documento para poder agregarle contenido
        documento.open();

        // 4. Marco azul alrededor de la hoja. PdfContentByte permite dibujar lineas y figuras
        PdfContentByte lienzo = escritor.getDirectContent();
        lienzo.setColorStroke(AZUL);
        lienzo.setLineWidth(3);
        lienzo.rectangle(25, 25, documento.getPageSize().getWidth() - 50, documento.getPageSize().getHeight() - 50);
        lienzo.stroke();

        // 5. Logos de extremo a extremo: TecNM a la izquierda e ITCH a la derecha.
        //    Se acomodan en una tabla de 2 columnas sin bordes
        PdfPTable logos = new PdfPTable(2);
        logos.setWidthPercentage(100);
        logos.addCell(celdaLogo("/static/imagen/logo_tecnm.png", Element.ALIGN_LEFT));
        logos.addCell(celdaLogo("/static/imagen/logo_itch.png", Element.ALIGN_RIGHT));
        documento.add(logos);

        // 6. Encabezado
        documento.add(centrado("TECNOLÓGICO NACIONAL DE MÉXICO", INSTITUCION, 0, 0));
        documento.add(centrado("Instituto Tecnológico de Chilpancingo", PLANTEL, 0, 14));
        documento.add(centrado("otorga la presente", TEXTO, 0, 2));
        documento.add(centrado("CONSTANCIA", TITULO, 0, 6));
        documento.add(centrado("a:", TEXTO, 0, 4));

        // 7. Nombre del participante y su numero de control (o RFC)
        documento.add(centrado(participante.getNombre() + " " + participante.getApellidos(), NOMBRE, 0, 2));
        if (participante.getNumeroControl() != null && !participante.getNumeroControl().isBlank()) {
            documento.add(centrado("Número de control / RFC: " + participante.getNumeroControl(), DATO, 0, 12));
        }

        // 8. Texto con los datos del evento
        String texto = "por su participación en el evento «" + evento.getTitulo() + "»"
                + (evento.getCategoria() != null ? ", de la categoría " + evento.getCategoria().getNombre() : "")
                + ", realizado en " + evento.getEspacio().getNombre() + " " + describirFechas(agenda)
                + ", de " + agenda.getHoraInicio() + " a " + agenda.getHoraFin() + " horas, con asistencia a "
                + describirAsistencia(diasAsistidos, agenda.getTotalDias());
        Paragraph descripcion = centrado(texto, TEXTO, 0, 14);
        descripcion.setIndentationLeft(40);
        descripcion.setIndentationRight(40);
        documento.add(descripcion);

        // 9. Lugar y fecha de emision
        documento.add(centrado("Chilpancingo de los Bravo, Guerrero, a "
                + constancia.getFechaEmision().toLocalDate().format(FECHA_LARGA) + ".", TEXTO, 0, 34));

        // 10. Firma de la directora
        documento.add(centrado("______________________________", TEXTO, 0, 0));
        documento.add(centrado("Directora", FIRMA, 2, 0));
        documento.add(centrado("Instituto Tecnológico de Chilpancingo", DATO, 0, 14));

        // 11. Pie con el folio, para poder verificar la constancia
        documento.add(centrado("Folio: " + constancia.getFolioUnico() + "   |   Generada por EventoITCH", PIE, 0, 0));

        // 12. Al cerrar el documento se terminan de escribir los bytes del PDF
        documento.close();
        return salida.toByteArray();
    }

    // reportes
    private static final Font SUBTITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Font.NORMAL, Color.BLACK);
    private static final Font ENCABEZADO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, Color.WHITE);
    private static final Font CELDA = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL, Color.BLACK);
    private static final Font CELDA_NEGRITA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, Color.BLACK);
    // Los mismos colores de la grafica de la pagina: azul para personas y naranja para asistencias
    private static final Color NARANJA = new Color(240, 163, 10);
    private static final Color GRIS_CLARO = new Color(230, 230, 230);

    // Arma el PDF de un reporte: el encabezado de la constancia (logos y nombre del Tecnologico),
    // los filtros, los totales, la tabla con el renglon total y una grafica de barras.
    // Hoja carta acostada para que quepan todas las columnas
    public static byte[] generarReporte(Reporte reporte) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.LETTER.rotate(), 40, 40, 30, 30);
        PdfWriter.getInstance(documento, salida);
        documento.addTitle("Reporte: " + reporte.getTipoReporte().getTitulo());
        documento.addAuthor("EventoITCH");
        documento.open();

        // 1. Encabezado igual al de la constancia: logos de extremo a extremo y el nombre de la institucion
        PdfPTable logos = new PdfPTable(2);
        logos.setWidthPercentage(100);
        logos.addCell(celdaLogo("/static/imagen/logo_tecnm.png", Element.ALIGN_LEFT));
        logos.addCell(celdaLogo("/static/imagen/logo_itch.png", Element.ALIGN_RIGHT));
        documento.add(logos);
        documento.add(centrado("TECNOLÓGICO NACIONAL DE MÉXICO", INSTITUCION, 0, 0));
        documento.add(centrado("Instituto Tecnológico de Chilpancingo", PLANTEL, 0, 10));

        // 2. Titulo, filtros y quien lo genero (si ya se guardo, tambien su numero)
        documento.add(centrado("REPORTE: " + reporte.getTipoReporte().getTitulo().toUpperCase(), SUBTITULO, 0, 4));
        documento.add(centrado(reporte.getParametrosFiltro(), DATO, 0, 2));
        String generado = reporte.getId() != null ? "Reporte " + reporte.getId() + " guardado el " : "Generado el ";
        documento.add(centrado(generado + reporte.getFechaGeneracion().toLocalDate().format(FECHA_LARGA)
                + " por " + reporte.getUsuario().getNombre() + " " + reporte.getUsuario().getApellidos(), DATO, 0, 8));

        // 3. Totales en una linea
        documento.add(centrado("Personas distintas que asistieron: " + reporte.getPersonasDistintas()
                + "     Asistencias registradas: " + reporte.getTotalAsistencias()
                + "     Inscritos: " + reporte.getTotalInscritos()
                + "     Constancias: " + reporte.getTotalConstancias(), CELDA_NEGRITA, 0, 10));

        if (reporte.getDetalles().isEmpty()) {
            documento.add(centrado("No hay eventos con esos filtros en ese rango de fechas.", TEXTO, 10, 10));
        } else {
            // 4. Tabla con los datos y el renglon total
            documento.add(tablaDelReporte(reporte));
            documento.add(new Paragraph(new Phrase("\"Personas que asistieron\" son las que fueron al menos un día entre "
                    + "las dos fechas; en el TOTAL, una persona que fue a dos eventos cuenta dos veces.", PIE)));

            // 5. Grafica de barras con su titulo y su leyenda. Van juntos dentro de una tabla de una sola celda
            //    con setKeepTogether(true): si no cabe en lo que queda de la hoja, se pasa completa a la siguiente
            PdfPCell contenido = new PdfPCell();
            contenido.setBorder(PdfPCell.NO_BORDER);
            contenido.addElement(centrado("Gráfica", SUBTITULO, 0, 6));
            contenido.addElement(graficaDeBarras(reporte));
            contenido.addElement(leyendaDeLaGrafica(reporte));
            PdfPTable seccionGrafica = new PdfPTable(1);
            seccionGrafica.setWidthPercentage(100);
            seccionGrafica.setSpacingBefore(14);
            seccionGrafica.setKeepTogether(true);
            seccionGrafica.addCell(contenido);
            documento.add(seccionGrafica);
        }

        documento.add(centrado("Generado por EventoITCH", PIE, 14, 0));
        documento.close();
        return salida.toByteArray();
    }

    // Tabla del reporte: las columnas cambian segun el tipo (igual que en la pagina)
    private static PdfPTable tablaDelReporte(Reporte reporte) {
        // Encabezados y ancho de cada columna (los anchos son proporcionales: 3 es el triple de 1)
        List<String> encabezados = new LinkedList<String>();
        List<Float> anchos = new LinkedList<Float>();
        encabezados.add(reporte.getTipoReporte().getColumna());
        anchos.add(3f);
        if (reporte.isConDescripcion()) {
            encabezados.add("Fechas y organizador");
            anchos.add(3.5f);
        }
        if (reporte.isConEventos()) {
            encabezados.add("Eventos");
            anchos.add(1f);
        }
        encabezados.add("Inscritos");
        anchos.add(1f);
        encabezados.add("Personas que asistieron");
        anchos.add(1.3f);
        encabezados.add("Asistencias registradas");
        anchos.add(1.3f);
        encabezados.add("Constancias");
        anchos.add(1.1f);

        float[] arregloAnchos = new float[anchos.size()];
        for (int i = 0; i < anchos.size(); i++) {
            arregloAnchos[i] = anchos.get(i);
        }
        PdfPTable tabla = new PdfPTable(arregloAnchos);
        tabla.setWidthPercentage(100);
        // Si la tabla no cabe en una hoja, el renglon de encabezados se repite en la siguiente
        tabla.setHeaderRows(1);

        // Encabezados en azul con letra blanca
        for (String encabezado : encabezados) {
            tabla.addCell(celda(encabezado, ENCABEZADO, Element.ALIGN_CENTER, AZUL));
        }
        // Un renglon por evento, categoria, estado o tipo de usuario
        for (ReporteDetalle detalle : reporte.getDetalles()) {
            tabla.addCell(celda(detalle.getNombre(), CELDA, Element.ALIGN_LEFT, null));
            if (reporte.isConDescripcion()) {
                tabla.addCell(celda(detalle.getDescripcion(), CELDA, Element.ALIGN_LEFT, null));
            }
            if (reporte.isConEventos()) {
                tabla.addCell(celda("" + detalle.getEventos(), CELDA, Element.ALIGN_RIGHT, null));
            }
            tabla.addCell(celda("" + detalle.getInscritos(), CELDA, Element.ALIGN_RIGHT, null));
            tabla.addCell(celda("" + detalle.getPersonas(), CELDA, Element.ALIGN_RIGHT, null));
            tabla.addCell(celda("" + detalle.getAsistencias(), CELDA, Element.ALIGN_RIGHT, null));
            tabla.addCell(celda("" + detalle.getConstancias(), CELDA, Element.ALIGN_RIGHT, null));
        }
        // Renglon total en gris y negritas
        tabla.addCell(celda("TOTAL", CELDA_NEGRITA, Element.ALIGN_LEFT, GRIS_CLARO));
        if (reporte.isConDescripcion()) {
            tabla.addCell(celda("", CELDA_NEGRITA, Element.ALIGN_LEFT, GRIS_CLARO));
        }
        if (reporte.isConEventos()) {
            tabla.addCell(celda("" + reporte.getTotalEventos(), CELDA_NEGRITA, Element.ALIGN_RIGHT, GRIS_CLARO));
        }
        tabla.addCell(celda("" + reporte.getTotalInscritos(), CELDA_NEGRITA, Element.ALIGN_RIGHT, GRIS_CLARO));
        tabla.addCell(celda("" + reporte.getTotalPersonas(), CELDA_NEGRITA, Element.ALIGN_RIGHT, GRIS_CLARO));
        tabla.addCell(celda("" + reporte.getTotalAsistencias(), CELDA_NEGRITA, Element.ALIGN_RIGHT, GRIS_CLARO));
        tabla.addCell(celda("" + reporte.getTotalConstancias(), CELDA_NEGRITA, Element.ALIGN_RIGHT, GRIS_CLARO));
        return tabla;
    }

    // Grafica de barras horizontales hecha con una tabla de 3 columnas: nombre | barra | cantidad.
    // Cada barra es una celda con color cuyo ancho es proporcional a la cantidad
    // (la cantidad mas grande ocupa todo el ancho). En "Eventos por estado" hay una barra por renglon;
    // en los demas reportes, dos: personas (azul) y asistencias (naranja)
    private static PdfPTable graficaDeBarras(Reporte reporte) {
        int maximo = 1;
        for (ReporteDetalle detalle : reporte.getDetalles()) {
            maximo = Math.max(maximo, reporte.isGraficaDeEventos() ? detalle.getEventos()
                    : Math.max(detalle.getPersonas(), detalle.getAsistencias()));
        }

        PdfPTable grafica = new PdfPTable(new float[]{3f, 9f, 1f});
        grafica.setWidthPercentage(100);
        for (ReporteDetalle detalle : reporte.getDetalles()) {
            PdfPCell nombre = celda(detalle.getNombre(), CELDA, Element.ALIGN_RIGHT, null);
            nombre.setBorder(PdfPCell.NO_BORDER);
            if (reporte.isGraficaDeEventos()) {
                grafica.addCell(nombre);
                grafica.addCell(barra(detalle.getEventos(), maximo, AZUL));
                grafica.addCell(cantidad(detalle.getEventos()));
            } else {
                // El nombre ocupa los dos renglones de sus barras (rowspan)
                nombre.setRowspan(2);
                grafica.addCell(nombre);
                grafica.addCell(barra(detalle.getPersonas(), maximo, AZUL));
                grafica.addCell(cantidad(detalle.getPersonas()));
                grafica.addCell(barra(detalle.getAsistencias(), maximo, NARANJA));
                grafica.addCell(cantidad(detalle.getAsistencias()));
            }
        }
        return grafica;
    }

    // Una barra: tabla de 2 celdas, la de color mide "valor" y la vacia lo que falta para llegar al maximo
    private static PdfPCell barra(int valor, int maximo, Color color) {
        PdfPCell contenedor = new PdfPCell();
        contenedor.setBorder(PdfPCell.NO_BORDER);
        contenedor.setPadding(2);
        if (valor > 0) {
            PdfPTable barra;
            if (valor >= maximo) {
                barra = new PdfPTable(1);
            } else {
                barra = new PdfPTable(new float[]{valor, maximo - valor});
            }
            barra.setWidthPercentage(100);
            PdfPCell relleno = new PdfPCell();
            relleno.setBackgroundColor(color);
            relleno.setBorder(PdfPCell.NO_BORDER);
            relleno.setFixedHeight(9);
            barra.addCell(relleno);
            if (valor < maximo) {
                PdfPCell vacio = new PdfPCell();
                vacio.setBorder(PdfPCell.NO_BORDER);
                vacio.setFixedHeight(9);
                barra.addCell(vacio);
            }
            contenedor.addElement(barra);
        }
        return contenedor;
    }

    // La cantidad que va a la derecha de cada barra
    private static PdfPCell cantidad(int valor) {
        PdfPCell celda = celda("" + valor, CELDA, Element.ALIGN_LEFT, null);
        celda.setBorder(PdfPCell.NO_BORDER);
        return celda;
    }

    // Leyenda: un cuadrito de cada color y lo que significa
    private static PdfPTable leyendaDeLaGrafica(Reporte reporte) {
        PdfPTable leyenda = new PdfPTable(new float[]{0.3f, 3f, 0.3f, 3f});
        leyenda.setWidthPercentage(50);
        leyenda.setSpacingBefore(6);
        leyenda.addCell(cuadroDeColor(AZUL));
        if (reporte.isGraficaDeEventos()) {
            PdfPCell texto = celda("Eventos", CELDA, Element.ALIGN_LEFT, null);
            texto.setBorder(PdfPCell.NO_BORDER);
            texto.setColspan(3);
            leyenda.addCell(texto);
        } else {
            PdfPCell personas = celda("Personas que asistieron", CELDA, Element.ALIGN_LEFT, null);
            personas.setBorder(PdfPCell.NO_BORDER);
            leyenda.addCell(personas);
            leyenda.addCell(cuadroDeColor(NARANJA));
            PdfPCell asistencias = celda("Asistencias registradas", CELDA, Element.ALIGN_LEFT, null);
            asistencias.setBorder(PdfPCell.NO_BORDER);
            leyenda.addCell(asistencias);
        }
        return leyenda;
    }

    private static PdfPCell cuadroDeColor(Color color) {
        PdfPCell cuadro = new PdfPCell();
        cuadro.setBackgroundColor(color);
        cuadro.setBorder(PdfPCell.NO_BORDER);
        cuadro.setFixedHeight(10);
        return cuadro;
    }

    // Celda de tabla con su texto, alineacion y color de fondo (null = sin color)
    private static PdfPCell celda(String texto, Font fuente, int alineacion, Color fondo) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(alineacion);
        celda.setPadding(4);
        if (fondo != null) {
            celda.setBackgroundColor(fondo);
        }
        return celda;
    }

    // Celda sin borde con un logo de la carpeta static/images del proyecto.
    // Si el logo no se pudo leer, la celda queda vacia y la constancia se genera sin el
    private static PdfPCell celdaLogo(String ruta, int alineacion) {
        PdfPCell celda = new PdfPCell();
        celda.setBorder(PdfPCell.NO_BORDER);
        try {
            URL rutaLogo = GeneradorPdf.class.getResource(ruta);
            Image logo = Image.getInstance(rutaLogo);
            logo.scaleToFit(75, 75);
            logo.setAlignment(alineacion);
            celda.addElement(logo);
        } catch (Exception e) {
            System.out.println("No se pudo agregar el logo " + ruta + ": " + e.getMessage());
        }
        return celda;
    }

    // Arma un parrafo centrado con espacio antes y despues
    private static Paragraph centrado(String texto, Font fuente, float espacioAntes, float espacioDespues) {
        Paragraph parrafo = new Paragraph(new Phrase(texto, fuente));
        parrafo.setAlignment(Element.ALIGN_CENTER);
        parrafo.setSpacingBefore(espacioAntes);
        parrafo.setSpacingAfter(espacioDespues);
        return parrafo;
    }

    // "el 10 de diciembre de 2026", "del 10 al 13 de diciembre de 2026"
    // o "del 28 de noviembre de 2026 al 2 de diciembre de 2026"
    private static String describirFechas(Agenda agenda) {
        LocalDate inicio = agenda.getFechaInicio();
        LocalDate fin = agenda.getFechaFin();
        if (inicio.equals(fin)) {
            return "el " + inicio.format(FECHA_LARGA);
        }
        if (inicio.getMonth() == fin.getMonth() && inicio.getYear() == fin.getYear()) {
            return "del " + inicio.getDayOfMonth() + " al " + fin.format(FECHA_LARGA);
        }
        return "del " + inicio.format(FECHA_LARGA) + " al " + fin.format(FECHA_LARGA);
    }

    // "su unico dia." / "los 4 dias del evento." / "3 de los 4 dias del evento."
    // (el organizador puede pedir menos del 100% de asistencia, asi que no siempre fueron todos los dias)
    private static String describirAsistencia(long diasAsistidos, long totalDias) {
        if (totalDias == 1) {
            return "su único día.";
        }
        if (diasAsistidos >= totalDias) {
            return "los " + totalDias + " días del evento.";
        }
        return diasAsistidos + " de los " + totalDias + " días del evento.";
    }
}
