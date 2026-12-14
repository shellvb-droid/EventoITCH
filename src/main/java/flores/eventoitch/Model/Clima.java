package flores.eventoitch.Model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Pronostico del clima de un dia de un evento al aire libre. Tabla "clima".
// Los datos los da el microservicio de clima (proyecto clima-servicio), que a su vez
// los consulta en la API externa Open-Meteo. Si el evento dura 3 dias, hay 3 registros
@Entity
@Table(name = "clima")
public class Clima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Muchos pronosticos -> un evento
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    private String ciudad;
    private Double latitud;
    private Double longitud;

    // Dia del evento al que corresponde este pronostico
    private LocalDate fechaPronostico;

    // Temperatura maxima del dia en grados centigrados
    private Double temperatura;

    // Probabilidad de lluvia de 0 a 100 (%)
    private Integer probabilidadLluvia;

    // Despejado, Nublado, Lluvia, Tormenta...
    private String condicionClimatica;

    // Velocidad maxima del viento en km/h
    private Double velocidadViento;

    // Cuando se le pregunto al microservicio
    private LocalDateTime fechaConsulta;

    // true = ese dia hay riesgo (mucha lluvia o mucho viento)
    private Boolean alertaRiesgo = false;

    // getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Evento getEvento() {
        return evento;
    }

    public void setEvento(Evento evento) {
        this.evento = evento;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public Double getLatitud() {
        return latitud;
    }

    public void setLatitud(Double latitud) {
        this.latitud = latitud;
    }

    public Double getLongitud() {
        return longitud;
    }

    public void setLongitud(Double longitud) {
        this.longitud = longitud;
    }

    public LocalDate getFechaPronostico() {
        return fechaPronostico;
    }

    public void setFechaPronostico(LocalDate fechaPronostico) {
        this.fechaPronostico = fechaPronostico;
    }

    public Double getTemperatura() {
        return temperatura;
    }

    public void setTemperatura(Double temperatura) {
        this.temperatura = temperatura;
    }

    public Integer getProbabilidadLluvia() {
        return probabilidadLluvia;
    }

    public void setProbabilidadLluvia(Integer probabilidadLluvia) {
        this.probabilidadLluvia = probabilidadLluvia;
    }

    public String getCondicionClimatica() {
        return condicionClimatica;
    }

    public void setCondicionClimatica(String condicionClimatica) {
        this.condicionClimatica = condicionClimatica;
    }

    public Double getVelocidadViento() {
        return velocidadViento;
    }

    public void setVelocidadViento(Double velocidadViento) {
        this.velocidadViento = velocidadViento;
    }

    public LocalDateTime getFechaConsulta() {
        return fechaConsulta;
    }

    public void setFechaConsulta(LocalDateTime fechaConsulta) {
        this.fechaConsulta = fechaConsulta;
    }

    public Boolean getAlertaRiesgo() {
        return alertaRiesgo;
    }

    public void setAlertaRiesgo(Boolean alertaRiesgo) {
        this.alertaRiesgo = alertaRiesgo;
    }

    @Override
    public String toString() {
        return "Clima [id=" + id + ", evento=" + (evento != null ? evento.getId() : null)
                + ", fechaPronostico=" + fechaPronostico + ", temperatura=" + temperatura
                + ", probabilidadLluvia=" + probabilidadLluvia + ", condicionClimatica=" + condicionClimatica
                + ", velocidadViento=" + velocidadViento + ", alertaRiesgo=" + alertaRiesgo + "]";
    }
}
