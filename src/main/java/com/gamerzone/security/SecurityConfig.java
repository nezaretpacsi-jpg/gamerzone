package com.gamerzone.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Encripta las contraseñas antes de guardarlas en MySQL
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Para simplificar el proyecto de curso se desactiva CSRF.
            // En un sitio real publicado se activaría.
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth
                // Páginas y rutas públicas
                .requestMatchers("/", "/index.html", "/error",
                        "/cliente/login.html", "/cliente/registro.html").permitAll()
                .requestMatchers("/api/auth/**", "/api/public/**", "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/login", "/logout").permitAll()
                // Solo el administrador
                .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                // Clientes con sesión iniciada
                .requestMatchers("/cliente/**", "/api/cliente/**").hasAnyRole("USER", "ADMIN")
                // Todo lo demás exige iniciar sesión
                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    boolean esAdmin = authentication.getAuthorities().stream()
                            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                    responderJson(response, 200, "{\"rol\":\"" + (esAdmin ? "ADMIN" : "USER") + "\"}");
                })
                .failureHandler((request, response, exception) -> {
                    String mensaje = (exception instanceof DisabledException)
                            ? "Tu cuenta está desactivada"
                            : "Correo o contraseña incorrectos";
                    responderJson(response, 401, "{\"error\":\"" + mensaje + "\"}");
                })
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler((request, response, authentication) ->
                        responderJson(response, 200, "{\"mensaje\":\"Sesión cerrada\"}"))
                .permitAll()
            )

            .exceptionHandling(ex -> ex
                // Sin sesión iniciada
                .authenticationEntryPoint((request, response, e) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        responderJson(response, 401, "{\"error\":\"Debes iniciar sesión\"}");
                    } else {
                        response.sendRedirect("/cliente/login.html");
                    }
                })
                // Con sesión pero sin permiso para esa ruta
                .accessDeniedHandler((request, response, e) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        responderJson(response, 403, "{\"error\":\"No tienes permiso\"}");
                    } else {
                        response.sendRedirect("/index.html");
                    }
                })
            );

        return http.build();
    }

    private void responderJson(HttpServletResponse response, int estado, String cuerpo) throws IOException {
        response.setStatus(estado);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(cuerpo);
    }
}