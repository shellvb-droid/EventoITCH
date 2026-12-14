package flores.climaservicio.Model;

// Lo que el microservicio le regresa a EventoITCH: el pronostico de un dia.
// Spring lo convierte a JSON solo, por ejemplo:
// {"fecha":"2026-11-25","temperatura":26.7,"probabilidadLluvia":94,"condicionClimatica":"Llovizna",
//  "velocidadViento":9.8,"alertaRiesgo":true}
public class Pronostico {

    private String fecha;
    private Double temperatura;          // maxima del dia, en grados centigrados
    private Integer probabilidadLluvia;  // de 0 a 100
    private String condicionClimatica;
    private Double velocidadViento;      // maxima del dia, en km/h
    private Boolean alertaRiesgo;

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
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

    public Boolean getAlertaRiesgo() {
        return alertaRiesgo;
    }

    public void setAlertaRiesgo(Boolean alertaRiesgo) {
        this.alertaRiesgo = alertaRiesgo;
    }

    @Override
    public String toString() {
        return "Pronostico [fecha=" + fecha + ", temperatura=" + temperatura + ", probabilidadLluvia="
                + probabilidadLluvia + ", condicionClimatica=" + condicionClimatica + ", velocidadViento="
                + velocidadViento + ", alertaRiesgo=" + alertaRiesgo + "]";
    }
}
