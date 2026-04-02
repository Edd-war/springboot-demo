// =====================================================================================
// ARCHIVO: SecurityConfig.java
// UBICACIÓN: com.example.demo.config
// PROPÓSITO: Configura la SEGURIDAD de toda la aplicación.
//            Define QUIÉN puede acceder al API y CÓMO se autentica.
//
// ¿QUÉ ES SPRING SECURITY?
// -------------------------
// Spring Security es el módulo de Spring que maneja:
//   - AUTENTICACIÓN: "¿Quién eres?" (verificar identidad con usuario/contraseña)
//   - AUTORIZACIÓN: "¿Qué puedes hacer?" (permisos y roles)
//   - PROTECCIÓN: CSRF, CORS, encabezados de seguridad, etc.
//
// Sin esta configuración, Spring Security bloquea TODAS las peticiones por defecto
// y muestra un formulario de login HTML — no es lo que queremos para un API REST.
//
// ¿QUÉ ES @Configuration?
// ------------------------
// Le dice a Spring: "Esta clase contiene configuración. Los métodos @Bean dentro
// de ella producen objetos que Spring debe registrar como Beans."
//
// ¿QUÉ ES @EnableWebSecurity?
// ----------------------------
// Activa la cadena de filtros de seguridad de Spring Security.
// Sin esto, nuestra configuración personalizada no tendría efecto.
//
// ¿CÓMO FUNCIONA LA SEGURIDAD EN SPRING?
// ----------------------------------------
// Spring Security usa una "cadena de filtros" (Filter Chain):
//   1. Llega una petición HTTP
//   2. Pasa por una serie de filtros (como checkpoints en un aeropuerto)
//   3. Cada filtro verifica algo: ¿tiene credenciales?, ¿tiene CSRF token?, etc.
//   4. Si pasa TODOS los filtros, la petición llega al Controller
//   5. Si falla algún filtro, se devuelve un error (ej: 401 Unauthorized)
//
// Con esta configuración, personalizamos QUÉ filtros se aplican y CÓMO.
// =====================================================================================
package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration       // ← "Esta clase contiene configuración de Spring"
@EnableWebSecurity   // ← "Activa la cadena de filtros de Spring Security"
public class SecurityConfig {

    // ==================================================================================
    // BEAN: SecurityFilterChain
    // ==================================================================================
    // Este Bean define las REGLAS de seguridad de la aplicación.
    //
    // @Bean: Le dice a Spring: "El objeto que retorna este método es un Bean.
    //        Regístralo y úsalo cuando alguien necesite un SecurityFilterChain."
    //
    // HttpSecurity http: Spring inyecta automáticamente este objeto que te permite
    // configurar la seguridad de forma fluida (patrón Builder).
    //
    // ¿QUÉ ES UN "BEAN" DE FORMA SIMPLE?
    // Es un objeto que Spring crea, gestiona y pone disponible para toda la app.
    // Cuando usas @Bean en un método, le dices a Spring:
    //   "Ejecuta este método, toma lo que retorne y guárdalo como Bean."
    // ==================================================================================
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // -----------------------------------------------------------------
                // CSRF (Cross-Site Request Forgery):
                // Es una protección contra ataques donde un sitio malicioso
                // hace peticiones a tu API haciéndose pasar por el usuario.
                //
                // Lo DESACTIVAMOS porque:
                // 1. Los APIs REST son stateless (sin sesiones) — CSRF necesita sesiones
                // 2. Nuestro API usa Basic Auth en cada petición, no cookies
                // 3. Lambda/API Gateway ya tiene sus propias protecciones
                //
                // En una aplicación web con formularios HTML, SÍ lo dejarías activado.
                // -----------------------------------------------------------------
                .csrf(csrf -> csrf.disable())

                // -----------------------------------------------------------------
                // POLÍTICA DE SESIONES: STATELESS
                // -----------------------------------------------------------------
                // SessionCreationPolicy.STATELESS le dice a Spring:
                // "NUNCA crees una sesión HTTP. Cada petición es independiente."
                //
                // ¿POR QUÉ STATELESS?
                // 1. AWS Lambda es efímero — no tiene memoria entre invocaciones
                // 2. Las APIs REST deben ser stateless por definición
                // 3. Cada petición debe incluir sus credenciales (Basic Auth)
                //
                // Sin esto, Spring intentaría crear sesiones (JSESSIONID cookie),
                // que no funcionan en Lambda porque cada invocación es una nueva instancia.
                // -----------------------------------------------------------------
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // -----------------------------------------------------------------
                // REGLAS DE AUTORIZACIÓN
                // -----------------------------------------------------------------
                // authorizeHttpRequests define QUIÉN puede acceder a QUÉ:
                //
                // .anyRequest().authenticated():
                // "TODAS las peticiones requieren autenticación (usuario y contraseña)."
                //
                // Alternativas que podrías usar:
                //   .requestMatchers("/api/public/**").permitAll()  → rutas públicas
                //   .requestMatchers("/api/admin/**").hasRole("ADMIN")  → solo admins
                //   .requestMatchers(HttpMethod.GET, "/api/**").permitAll()  → GETs públicos
                // -----------------------------------------------------------------
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated())

                // -----------------------------------------------------------------
                // AUTENTICACIÓN: HTTP Basic
                // -----------------------------------------------------------------
                // httpBasic = "Autenticación Básica HTTP"
                // El cliente envía usuario y contraseña codificados en Base64
                // en el header "Authorization" de cada petición.
                //
                // Formato: Authorization: Basic base64(usuario:contraseña)
                // Ejemplo: Authorization: Basic ZGV2aW5hZG1pbjpJQk1fQ2xvdWRfMjAyNiE=
                //
                // ¿ES SEGURO?
                // Base64 NO es encriptación — es solo codificación (se puede decodificar).
                // Es seguro SOLO si se usa con HTTPS (que API Gateway proporciona por defecto).
                //
                // Para producción, deberías usar JWT Tokens o AWS IAM Authentication.
                // Basic Auth está bien para desarrollo y aprendizaje.
                //
                // Customizer.withDefaults(): Usa la configuración por defecto de Basic Auth.
                // -----------------------------------------------------------------
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    // ==================================================================================
    // BEAN: InMemoryUserDetailsManager
    // ==================================================================================
    // Define los USUARIOS que pueden autenticarse en el API.
    // "InMemory" = los usuarios están guardados en MEMORIA (RAM), no en una base de datos.
    //
    // ¿CUÁNDO USAR InMemory vs BASE DE DATOS?
    // - InMemory: Desarrollo, pruebas, prototipos, o apps con 1-2 usuarios fijos
    // - Base de datos: Producción con muchos usuarios que cambian
    // - AWS Cognito/IAM: Producción en AWS (la opción recomendada)
    //
    // User.builder(): Usa el patrón Builder para construir un UserDetails.
    // El patrón Builder permite crear objetos complejos paso a paso:
    //   User.builder().username("x").password("y").roles("z").build()
    // Es más legible que un constructor con muchos parámetros.
    // ==================================================================================
    @Bean
    public InMemoryUserDetailsManager userDetailsService() {
        UserDetails user = User.builder()
                .username("devinadmin")
                // {noop} = "No Operation Password Encoder"
                // Le dice a Spring: "Esta contraseña está en TEXTO PLANO, no la desencriptes."
                //
                // En producción usarías:
                //   {bcrypt}$2a$10$... → contraseña encriptada con BCrypt
                //   {argon2}... → encriptada con Argon2
                //
                // Spring necesita saber QUÉ algoritmo se usó para poder verificar
                // la contraseña cuando el usuario se autentica.
                .password("{noop}IBM_Cloud_2026!")
                // roles("ADMIN") → Este usuario tiene el rol "ADMIN".
                // Los roles se usan para autorización granular:
                //   .requestMatchers("/admin/**").hasRole("ADMIN")
                // Internamente, Spring guarda esto como "ROLE_ADMIN".
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(user);
    }
}
