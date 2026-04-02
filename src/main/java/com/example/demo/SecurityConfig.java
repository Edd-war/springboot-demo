package com.example.demo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;
// Importamos la política de sesiones
import org.springframework.security.config.http.SessionCreationPolicy;
// Nuevas importaciones para el gestor de usuarios:
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                // NUEVO: Le decimos a Spring que nuestra API no tiene estado (Stateless)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    // EL NUEVO BEAN: Definimos explícitamente a nuestro usuario en memoria
    @Bean
    public InMemoryUserDetailsManager userDetailsService() {
        UserDetails user = User.builder()
                .username("devinadmin")
                // El {noop} le indica a Spring que la contraseña está en texto plano y no
                // encriptada con Bcrypt
                .password("{noop}IBM_Cloud_2026!")
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(user);
    }
}