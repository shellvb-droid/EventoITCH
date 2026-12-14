package flores.eventoitch.Model;

// no es una entidad (no tiene @Entity ni tabla): es solo el "molde" para recibir lo que
// regresa el microservicio de clima. Spring convierte el JSON que llega, por ejemplo
// {"fecha":"2026-11-25","temperatura":24.3,"probabilidadLluvia":70,...}, a objetos de esta clase
// (cada nombre del JSON se copia al atributo que se llama igual)
public class PronosticoClima {

    private String fecha;                // "2026-11-25"
    private Double temperatura;          // maxima del dia, en grados centigrados
    private Integer probabilidadLluvia;  // de 0 a 100
    private String condicionClimatica;   // "Lluvia", "Despejado"...
    private Double velocidadViento;      // km/h
    private Boolean alertaRiesgo;        // true si el microservicio detecto riesgo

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
        return "PronosticoClima [fecha=" + fecha + ", temperatura=" + temperatura + ", probabilidadLluvia="
                + probabilidadLluvia + ", condicionClimatica=" + condicionClimatica + ", velocidadViento="
                + velocidadViento + ", alertaRiesgo=" + alertaRiesgo + "]";
    }
}
