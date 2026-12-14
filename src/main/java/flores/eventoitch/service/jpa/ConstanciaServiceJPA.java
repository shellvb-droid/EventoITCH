package flores.eventoitch.service.jpa;

import flores.eventoitch.Model.Agenda;
import flores.eventoitch.Model.Constancia;
import flores.eventoitch.Model.EstadoEvento;
import flores.eventoitch.Model.EstadoInscripcion;
import flores.eventoitch.Model.Evento;
import flores.eventoitch.Model.Inscripcion;
import flores.eventoitch.repositorio.ConstanciaRepository;
import flores.eventoitch.service.IAgendaService;
import flores.eventoitch.service.IAsistenciaService;
import flores.eventoitch.service.IConstanciaService;
import flores.eventoitch.service.IEventoService;
import flores.eventoitch.service.IInscripcionService;
import flores.eventoitch.service.INotificacionService;
import flores.eventoitch.util.GeneradorPdf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

@Service
public class ConstanciaServiceJPA implements IConstanciaService {

    @Autowired
    private ConstanciaRepository repoConstancia;

    @Autowired
    private IEventoService eventoService;

    @Autowired
    private IAgendaService agendaService;

    @Autowired
    private IInscripcionService inscripcionService;

    @Autowired
    private IAsistenciaService asistenciaService;

    @Autowired
    private INotificacionService notificacionService;

    // Carpeta donde se guardan los PDF (application.properties)
    @Value("${eventoitch.ruta.pdf}")
    private String rutaPdf;

    // consultas

    @Override
    public List<Constancia> buscarTodas() {
        return repoConstancia.findAll(Sort.by(Sort.Direction.DESC, "fechaEmision", "id"));
    }

    @Override
    public Constancia buscarPorId(Integer id) {
        Optional<Constancia> optional = repoConstancia.findById(id);
        if (optional.isPresent())
            return optional.get();
        return null;
    }

    @Override
    public List<Constancia> buscarPorParticipante(Integer idUsuario) {
        return repoConstancia.findByEstudianteIdOrderByFechaEmisionDesc(idUsuario);
    }

    @Override
    public List<Constancia> buscarPorEvento(Integer idEvento) {
        return repoConstancia.findByEventoIdOrderByFolioUnicoAsc(idEvento);
    }

    // generar

    @Override
    public String revisarSiSePuedenGenerar(Integer idEvento) {
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        if (evento == null) {
            return "No se encontro el evento";
        }
        // Las constancias se dan cuando el evento ya termino y el organizador lo marco FINALIZADO
        if (evento.getEstado() != EstadoEvento.FINALIZADO) {
            return "Primero marca el evento como FINALIZADO (editar evento) para poder generar sus constancias";
        }
        if (agendaService.buscarAgendaDeEvento(idEvento) == null) {
            return "El evento no tiene horario en la agenda";
        }
        return null;
    }

    @Override
    public List<Constancia> generarConstanciasDeEvento(Integer idEvento) {
        List<Constancia> nuevas = new LinkedList<Constancia>();
        Evento evento = eventoService.buscarEventoPorId(idEvento);
        Agenda agenda = agendaService.buscarAgendaDeEvento(idEvento);
        long diasDelEvento = agenda.getTotalDias();

        for (Inscripcion inscripcion : inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.INSCRITO)) {
            // 1) Solo quien llego al porcentaje de asistencia que pidio el organizador.
            //    Por ejemplo, 4 dias con 75% -> necesita 3 dias
            long diasAsistidos = asistenciaService.contarAsistencias(inscripcion.getId());
            if (diasAsistidos < evento.diasMinimos(diasDelEvento)) {
                continue;
            }
            // 2) Si ya tiene su constancia, no se genera otra
            if (repoConstancia.findByEstudianteIdAndEventoId(inscripcion.getEstudiante().getId(), idEvento) != null) {
                continue;
            }

            // 3) Primero se guarda para que MySQL le asigne el id; con ese id se arma el folio
            Constancia constancia = new Constancia();
            constancia.setEstudiante(inscripcion.getEstudiante());
            constancia.setEvento(evento);
            constancia.setFechaEmision(LocalDateTime.now());
            constancia.setPlantillaUsada(GeneradorPdf.PLANTILLA);
            repoConstancia.save(constancia);

            // Folio: ITCH-ano-id con 5 digitos, por ejemplo ITCH-2026-00001
            constancia.setFolioUnico(String.format("ITCH-%d-%05d", constancia.getFechaEmision().getYear(),
                    constancia.getId()));
            constancia.setUrlDocumentoPDF(constancia.getFolioUnico() + ".pdf");

            // 4) Se arma el PDF y se guarda en la carpeta
            guardarArchivo(constancia, agenda, diasAsistidos);
            repoConstancia.save(constancia);
            nuevas.add(constancia);

            // 5) Aviso al participante
            notificacionService.enviar(inscripcion.getEstudiante(), "Tu constancia está lista",
                    "Ya puedes descargar tu constancia de " + evento.getTitulo() + ". Folio: "
                            + constancia.getFolioUnico() + ".");
            System.out.println("Constancia generada: " + constancia);
        }
        return nuevas;
    }

    @Override
    public byte[] obtenerPdf(Constancia constancia) {
        File archivo = new File(rutaPdf + constancia.getUrlDocumentoPDF());
        try {
            // Si alguien borro el archivo de la carpeta, se vuelve a generar con los mismos datos
            if (!archivo.exists()) {
                Agenda agenda = agendaService.buscarAgendaDeEvento(constancia.getEvento().getId());
                Inscripcion inscripcion = inscripcionService.buscarPorEventoYParticipante(
                        constancia.getEvento().getId(), constancia.getEstudiante().getId());
                long diasAsistidos = inscripcion != null
                        ? asistenciaService.contarAsistencias(inscripcion.getId()) : agenda.getTotalDias();
                guardarArchivo(constancia, agenda, diasAsistidos);
            }
            // Files.readAllBytes lee todo el archivo y lo regresa como arreglo de bytes
            return Files.readAllBytes(archivo.toPath());
        } catch (IOException e) {
            System.out.println("Error al leer la constancia: " + e.getMessage());
            return null;
        }
    }

    // Genera el PDF y lo escribe en la carpeta de constancias (la crea si no existe)
    private void guardarArchivo(Constancia constancia, Agenda agenda, long diasAsistidos) {
        byte[] pdf = GeneradorPdf.generarConstancia(constancia, agenda, diasAsistidos);
        File carpeta = new File(rutaPdf);
        if (!carpeta.exists()) {
            carpeta.mkdirs();
        }
        try {
            // Files.write crea el archivo (o lo reemplaza) con los bytes del PDF
            Files.write(new File(carpeta, constancia.getUrlDocumentoPDF()).toPath(), pdf);
        } catch (IOException e) {
            System.out.println("Error al guardar la constancia: " + e.getMessage());
        }
    }

    // busquedas

    @Override
    public List<Constancia> buscarPorFolio(String folio) {
        return repoConstancia.findByFolioUnicoContaining(folio.trim());
    }

    @Override
    public List<Constancia> buscarPorNombreParticipante(String nombre) {
        return repoConstancia.findByEstudianteNombreContaining(nombre.trim());
    }

    @Override
    public List<Constancia> buscarPorNombreEvento(String titulo) {
        return repoConstancia.findByEventoTituloContaining(titulo.trim());
    }
}
