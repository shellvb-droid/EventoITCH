package flores.eventoitch.Model;

import jakarta.persistence.*;

// Es la entidad principal del sistema: un evento del instituto.
// Se guarda en la tabla "evento" y se relaciona con categoria, espacio y usuario
@Entity
@Table(name = "evento")
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // El nombre del evento; en el proyecto se le llama "titulo"
    private String titulo;

    private String descripcion;

    // relaciones

    // Muchos eventos -> una categoria.
    // @JoinColumn crea en la tabla evento la columna "idCategoria",
    // que es llave foranea hacia categoria(id)
    @ManyToOne
    @JoinColumn(name = "idCategoria")
    private Categoria categoria;

    // Muchos eventos -> un espacio. Columna: idEspacio
    @ManyToOne
    @JoinColumn(name = "idEspacio")
    private Espacio espacio;

    // Muchos eventos -> un organizador (que es un Usuario). Columna: idOrganizador
    @ManyToOne
    @JoinColumn(name = "idOrganizador")
    private Usuario organizador;

    // Cuantas personas se pueden inscribir como maximo
    private Integer cupoMaximo;

    // No se captura en el formulario: el servicio lo copia del espacio elegido
    private Boolean esAlAireLibre;

    // Todo evento nuevo nace PROGRAMADO; despues se cambia al editarlo
    @Enumerated(EnumType.STRING)
    private EstadoEvento estado = EstadoEvento.PROGRAMADO;

    // Imagen propia del evento (nombre del archivo en la carpeta de imagenes).
    // Es opcional: si no tiene, se muestra la foto del espacio donde se hace
    private String imagen;

    // Porcentaje minimo de asistencia para recibir la constancia (de 1 a 100).
    // Lo decide el organizador o el administrador. 100 = tiene que venir todos los dias
    private Integer porcentajeAsistencia = 100;

    // metodo de apoyo
    // Cuantos dias necesita asistir una persona para su constancia, si el evento dura "totalDias".
    // Se redondea hacia arriba: con 4 dias y 80% salen 3.2 dias, asi que necesita 4.
    // La formula (a + b - 1) / b es la division entera redondeada hacia arriba
    public long diasMinimos(long totalDias) {
        int porcentaje = porcentajeAsistencia != null ? porcentajeAsistencia : 100;
        return (totalDias * porcentaje + 99) / 100;
    }

    // La imagen que se ve en las tarjetas: la del evento, o si no tiene, la del espacio.
    // En Thymeleaf se usa como ${evento.imagenParaMostrar}
    public String getImagenParaMostrar() {
        if (imagen != null && !imagen.isBlank()) {
            return imagen;
        }
        if (espacio != null && espacio.getFotoLugar() != null && !espacio.getFotoLugar().isBlank()) {
            return espacio.getFotoLugar();
        }
        return "noImagen.jpg";
    }

    // getters y setters

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Espacio getEspacio() {
        return espacio;
    }

    public void setEspacio(Espacio espacio) {
        this.espacio = espacio;
    }

    public Usuario getOrganizador() {
        return organizador;
    }

    public void setOrganizador(Usuario organizador) {
        this.organizador = organizador;
    }

    public Integer getCupoMaximo() {
        return cupoMaximo;
    }

    public void setCupoMaximo(Integer cupoMaximo) {
        this.cupoMaximo = cupoMaximo;
    }

    public Boolean getEsAlAireLibre() {
        return esAlAireLibre;
    }

    public void setEsAlAireLibre(Boolean esAlAireLibre) {
        this.esAlAireLibre = esAlAireLibre;
    }

    public Integer getPorcentajeAsistencia() {
        return porcentajeAsistencia;
    }

    public void setPorcentajeAsistencia(Integer porcentajeAsistencia) {
        this.porcentajeAsistencia = porcentajeAsistencia;
    }

    public EstadoEvento getEstado() {
        return estado;
    }

    public void setEstado(EstadoEvento estado) {
        this.estado = estado;
    }

    // Para imprimir el evento en la consola
    @Override
    public String toString() {
        return "Evento [id=" + id + ", titulo=" + titulo + ", descripcion=" + descripcion
                + ", categoria=" + categoria + ", espacio=" + espacio
                + ", organizador=" + organizador + ", cupoMaximo=" + cupoMaximo
                + ", esAlAireLibre=" + esAlAireLibre + ", estado=" + estado
                + ", porcentajeAsistencia=" + porcentajeAsistencia + "]";
    }
}