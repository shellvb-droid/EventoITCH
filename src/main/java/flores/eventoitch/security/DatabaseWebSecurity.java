package flores.eventoitch.security;

import javax.sql.DataSource;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

// Spring Security revisa los usuarios en la base de datos.
// Las credenciales estan en la tabla autenticacion y el rol es el tipo de usuario (tabla tipousuario)

// anotacion para indicar que es una configuracion
@Configuration

// anotacion para indicar que se utiliza la seguridad web de Spring Security
@EnableWebSecurity
public class DatabaseWebSecurity {

    // Nombres de los roles (son los nombres de la tabla tipousuario)
    private static final String ESTUDIANTE = "ESTUDIANTE";
    private static final String DOCENTE = "DOCENTE";
    private static final String INVITADO = "INVITADO";
    private static final String ORGANIZADOR = "ORGANIZADOR";
    private static final String ADMINISTRADOR = "ADMINISTRADOR";

    @Bean
    UserDetailsManager usuarios(DataSource dataSource) {
        JdbcUserDetailsManager users = new JdbcUserDetailsManager(dataSource);
        // 1) username, contrasena cifrada y si esta activo (estatus 1 = puede entrar, 0 = bloqueado)
        users.setUsersByUsernameQuery("select a.username, a.passwordHash, u.estatus from autenticacion a "
                + "inner join usuario u on u.id = a.idUsuario where a.username = ?");
        // 2) su rol: el nombre del tipo de usuario (ESTUDIANTE, DOCENTE, ...)
        users.setAuthoritiesByUsernameQuery("select a.username, t.nombre from autenticacion a "
                + "inner join tipousuario t on t.id = a.idRol where a.username = ?");
        return users;
    }

    // las contrasenas se guardan cifradas con BCrypt; Spring Security usa este bean
    // para cifrar al registrar y para comparar al iniciar sesion
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filtrosUsuarios(HttpSecurity http) throws Exception {

        // Las reglas se revisan de arriba hacia abajo: la primera que coincide con la URL es la que se aplica.
        // Por eso las rutas especificas van antes que las generales (por ejemplo /asistencia/validar/** antes que /asistencia/**)
        http.authorizeHttpRequests(auth -> auth

                // Sin iniciar sesion: la pagina de inicio (eventos presentes y futuros), ingresar, registrarse,
                // los estilos, las imagenes, los archivos JavaScript (Chart.js para las graficas)
                // y la pagina de error ("No tienes acceso")
                .requestMatchers("/", "/login", "/registro", "/guardarregistro",
                        "/css/**", "/imagen/**", "/logos/**", "/js/**", "/error").permitAll()

                // cambiar la propia contrasena: cualquiera con sesion iniciada
                .requestMatchers("/cuenta/**").authenticated()

                // usuarios (solo administrador)
                .requestMatchers("/usuario/**").hasAuthority(ADMINISTRADOR)

                // Categorias y espacios: solo administrador
                .requestMatchers("/categoria/**", "/espacio/**").hasAuthority(ADMINISTRADOR)

                // solicitudes para ser organizador
                // Las manda un estudiante o un docente; las revisa solo el administrador
                .requestMatchers("/solicitudorganizador/solicitar", "/solicitudorganizador/guardar")
                        .hasAnyAuthority(ESTUDIANTE, DOCENTE)
                .requestMatchers("/solicitudorganizador/**").hasAuthority(ADMINISTRADOR)

                // mi cuenta
                // Mis asistencias: el invitado no tiene esta opcion
                .requestMatchers("/mi/asistencias").hasAnyAuthority(ESTUDIANTE, DOCENTE, ORGANIZADOR, ADMINISTRADOR)
                // Inscribirse o solicitar inscripcion, mis inscripciones, mis QR y mis constancias.
                // (al docente sin inscripciones, el controlador le muestra "No tienes acceso" en QR y constancias)
                // El administrador tambien puede abrirlas; inscribirse no le aplica porque ya administra todos los eventos
                .requestMatchers("/mi/**").hasAnyAuthority(ESTUDIANTE, DOCENTE, INVITADO, ORGANIZADOR, ADMINISTRADOR)

                // asistencia
                // Escanear el QR del evento con su propio celular: cualquier participante
                .requestMatchers("/asistencia/registrarme/**").hasAnyAuthority(ESTUDIANTE, DOCENTE, INVITADO, ORGANIZADOR)
                // Buscar estudiantes: lo usa sobre todo el docente
                .requestMatchers("/asistencia/estudiantes").hasAnyAuthority(DOCENTE, ORGANIZADOR, ADMINISTRADOR)
                // Historial de asistencias de una persona. El estudiante solo ve el suyo y el docente
                // el suyo y el de los estudiantes (lo revisa el controlador)
                .requestMatchers("/asistencia/historial/**").hasAnyAuthority(ESTUDIANTE, DOCENTE, ORGANIZADOR, ADMINISTRADOR)
                // Cambiar o eliminar una asistencia y registrar dias pasados: solo administrador
                .requestMatchers("/asistencia/cambiarasistio", "/asistencia/eliminarasistencia",
                        "/asistencia/registrardiapasado").hasAuthority(ADMINISTRADOR)
                // Lo demas de asistencia (escanear QR personales, registro rapido, pase de lista)
                .requestMatchers("/asistencia/**").hasAnyAuthority(ORGANIZADOR, ADMINISTRADOR)

                // qr y constancias
                // QR del evento para proyectarlo: organizador y administrador
                .requestMatchers("/qr/evento/**").hasAnyAuthority(ORGANIZADOR, ADMINISTRADOR)
                // QR personales, vista previa y descarga de la constancia: con sesion iniciada.
                // El controlador revisa que sean suyos (o que sea el organizador del evento o el administrador)
                .requestMatchers("/qr/**", "/constancia/vistapreviaconstancia/**",
                        "/constancia/descargarconstancia/**").authenticated()

                // clima
                // Las alertas de clima las pueden ver todos los que iniciaron sesion
                .requestMatchers("/clima/listarclima").authenticated()
                // Consultar el clima y decidir que hacer con un evento en riesgo
                .requestMatchers("/clima/**").hasAnyAuthority(ORGANIZADOR, ADMINISTRADOR)

                // notificaciones
                // Cada quien ve las suyas; el administrador ve todas (lo revisa el controlador)
                .requestMatchers("/notificacion/**").authenticated()

                // modulos del organizador
                // Eventos, agenda, inscripciones (y sus solicitudes), participantes, constancias y reportes.
                // El organizador solo ve sus eventos (lo revisa cada controlador)
                .requestMatchers("/evento/**", "/agenda/**", "/inscripcion/**", "/participante/**",
                        "/constancia/**", "/reporte/**").hasAnyAuthority(ORGANIZADOR, ADMINISTRADOR)

                // Todas las demas URLs: solo el administrador
                .anyRequest().hasAuthority(ADMINISTRADOR))

                // Pagina de login propia; no requiere autenticacion.
                // Al entrar va al inicio, o a la pagina que queria abrir antes de que le pidieran iniciar sesion
                // (por ejemplo, el QR del evento que escaneo con el celular)
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", false).permitAll());

        // Vista previa de los PDF: Spring Security no deja mostrar las paginas del sistema dentro de un iframe
        // (proteccion contra "clickjacking"). sameOrigin lo permite solo si el iframe esta en una pagina
        // del mismo sistema, que es lo que hace la vista previa
        http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }
}
