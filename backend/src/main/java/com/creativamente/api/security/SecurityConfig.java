package com.creativamente.api.security;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

// Configura CORS, sesión stateless con JWT y reglas de acceso por rol
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final String[] allowedOrigins;

    public SecurityConfig(
            JwtAuthFilter jwtAuthFilter,
            // Lista separada por comas; configurable con la variable de entorno CORS_ORIGINS
            @Value("${cors.allowed-origins}") String[] allowedOrigins
    ) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Respuestas JSON claras: 401 sin token/token vencido, 403 sin permisos para el rol
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            response.getWriter().write(
                                    "{\"status\":401,\"error\":\"No autenticado\",\"message\":\"Token ausente, inválido o expirado\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(403);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding("UTF-8");
                            response.getWriter().write(
                                    "{\"status\":403,\"error\":\"Acceso denegado\",\"message\":\"Tu rol no tiene permisos para este recurso\"}");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        // Preflight CORS (el navegador lo envía antes de PATCH/PUT/DELETE y de peticiones con Authorization)
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                "/api/v1/auth/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/proyectos/**")
                        .hasAnyRole("ADMIN", "DIRECTOR", "CLIENTE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/proyectos/**")
                        .hasAnyRole("ADMIN", "DIRECTOR")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/proyectos/**")
                        .hasAnyRole("ADMIN", "DIRECTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/proyectos/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/tareas/**")
                        .hasAnyRole("ADMIN", "DIRECTOR", "ESPECIALISTA")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/tareas/**")
                        .hasAnyRole("ADMIN", "DIRECTOR", "ESPECIALISTA")
                        .requestMatchers("/api/v1/tareas/**")
                        .hasAnyRole("ADMIN", "DIRECTOR")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Orígenes del frontend y del API Gateway (variable CORS_ORIGINS en EC2)
        config.setAllowedOrigins(Arrays.stream(allowedOrigins).map(String::trim).filter(o -> !o.isEmpty()).toList());
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
