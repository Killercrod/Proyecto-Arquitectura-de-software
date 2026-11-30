package com.corvus.corvus_backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
/**
 * Seguridad de la API: rutas públicas, validación de JWT, CORS y cifrado de contraseñas.
 * <p>Son públicos el login, las consultas de productos, categorías y eventos, y
 * {@code GET /uploads/**}. Todo lo demás exige token.
 */
@Configuration
public class SecurityConfig {

    /**
     * Reglas de acceso, sin sesiones en el servidor.
     *
     * @param http configurador de seguridad
     * @return la cadena de filtros; responde 401 en JSON si el token falta o no es válido
     * @throws Exception si la configuración no es válida
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Respuesta { success: false, message } cuando falta el token o no es válido
        AuthenticationEntryPoint unauthorized = (request, response, ex) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            writeBody(response, "Sesión no válida o expirada. Inicia sesión nuevamente");
        };

        http
                .csrf(csrf -> csrf.disable())                 // API con token, sin cookies: no aplica CSRF
                .cors(Customizer.withDefaults())              // usa el bean corsConfigurationSource
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Públicas: login y todo lo que muestra el catálogo
                        .requestMatchers(HttpMethod.POST, "/api/v1/admins/login").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/products/**", "/api/v1/categories/**", "/api/v1/events/**", "/uploads/**").permitAll()
                        // Todo lo demás (crear, editar, borrar, admins) exige token
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized))   // sin token
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(Customizer.withDefaults())                             // lee "Authorization: Bearer <token>"
                        .authenticationEntryPoint(unauthorized));                   // token inválido o vencido

        return http.build();
    }

    private static void writeBody(HttpServletResponse response, String message) throws IOException {
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }

    /**
     * Permite que el frontend llame a la API desde su origen.
     *
     * @param origin origen permitido ({@code app.cors.allowed-origin})
     * @return la configuración CORS
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origin}") String origin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }


    /**
     * Cifrado de contraseñas.
     *
     * @return cifrador BCrypt con costo 12
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // JWT 

    /**
     * Clave de los tokens.
     *
     * @param secret clave de {@code app.jwt.secret}
     * @return clave HMAC-SHA256 para firmar y validar tokens
     */
    @Bean
    public SecretKey jwtKey(@Value("${app.jwt.secret}") String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /**
     * Emisor de tokens.
     *
     * @param jwtKey clave de firma
     * @return generador de tokens, usado al iniciar sesión
     */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
    }

    /**
     * Validador de tokens.
     *
     * @param jwtKey clave de firma
     * @return validador de los tokens de cada petición protegida
     */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtKey) {
        return NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}