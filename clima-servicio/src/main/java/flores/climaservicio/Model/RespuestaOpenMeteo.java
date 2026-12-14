package flores.climaservicio.Model;

import java.util.List;

// Molde para leer la respuesta de Open-Meteo. Solo nos interesa la parte "daily":
// {"daily": {"time": ["2026-11-25", ...], "temperature_2m_max": [26.7, ...],
//            "precipitation_probability_max": [94, ...], "wind_speed_10m_max": [9.8, ...],
//            "weather_code": [53, ...]}}
// Cada lista trae un dato por dia: la posicion 0 es el primer dia, la 1 el segundo, etc.
// Los atributos se llaman igual que en el JSON para que Spring los llene solo
public class RespuestaOpenMeteo {

    private DatosDiarios daily;

    public DatosDiarios getDaily() {
        return daily;
    }

    public void setDaily(DatosDiarios daily) {
        this.daily = daily;
    }

    // Clase dentro de otra clase ("static" para que se pueda crear sola): la parte "daily" del JSON
    public static class DatosDiarios {
        private List<String> time;
        private List<Double> temperature_2m_max;
        private List<Integer> precipitation_probability_max;
        private List<Double> wind_speed_10m_max;
        private List<Integer> weather_code;

        public List<String> getTime() {
            return time;
        }

        public void setTime(List<String> time) {
            this.time = time;
        }

        public List<Double> getTemperature_2m_max() {
            return temperature_2m_max;
        }

        public void setTemperature_2m_max(List<Double> temperature_2m_max) {
            this.temperature_2m_max = temperature_2m_max;
        }

        public List<Integer> getPrecipitation_probability_max() {
            return precipitation_probability_max;
        }

        public void setPrecipitation_probability_max(List<Integer> precipitation_probability_max) {
            this.precipitation_probability_max = precipitation_probability_max;
        }

        public List<Double> getWind_speed_10m_max() {
            return wind_speed_10m_max;
        }

        public void setWind_speed_10m_max(List<Double> wind_speed_10m_max) {
            this.wind_speed_10m_max = wind_speed_10m_max;
        }

        public List<Integer> getWeather_code() {
            return weather_code;
        }

        public void setWeather_code(List<Integer> weather_code) {
            this.weather_code = weather_code;
        }
    }
}
