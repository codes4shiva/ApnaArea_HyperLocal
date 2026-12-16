package com.apnaarea.config;

import com.apnaarea.filter.ContentCachingFilterWrapper;
import com.apnaarea.filter.RateLimitFilter;
import com.apnaarea.filter.SecurityHeadersFilter;
import com.apnaarea.security.JwtAuthenticationEntryPoint;
import com.apnaarea.security.JwtAccessDeniedHandler;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.ExceptionTranslationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;
    private final String jwtSecret;
    private final String corsOrigins;

    public SecurityConfig(
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            JwtAccessDeniedHandler jwtAccessDeniedHandler,
            @org.springframework.beans.factory.annotation.Value("${jwt.secret}") String jwtSecret,
            @org.springframework.beans.factory.annotation.Value("${spring.web.cors.allowed-origins:}") String corsOrigins) {
        if (jwtSecret == null || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("jwt.secret must be at least 32 bytes");
        }
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
        this.jwtSecret = jwtSecret;
        this.corsOrigins = corsOrigins;
    }

    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
        return new com.fasterxml.jackson.databind.ObjectMapper();
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        byte[] secretBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        OctetSequenceKey key = new OctetSequenceKey.Builder(secretBytes)
            .keyID(UUID.randomUUID().toString())
            .algorithm(JWSAlgorithm.HS256)
            .build();
        JWKSet jwkSet = new JWKSet(key);
        JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(jwkSet);
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        byte[] bytes = jwtSecret.getBytes();
        SecretKeySpec originalKey = new SecretKeySpec(bytes, 0, bytes.length, "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(originalKey).build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Parse configured origins and ensure localhost:5173 (default Vite dev server) is included
        List<String> origins = Arrays.stream(corsOrigins.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
        
        // Always include Vite dev server for local development
        java.util.List<String> allOrigins = new java.util.ArrayList<>(origins);
        if (!allOrigins.contains("http://localhost:5173")) {
            allOrigins.add("http://localhost:5173");
        }
        
        configuration.setAllowedOrigins(allOrigins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ContentCachingFilterWrapper contentCachingFilter, RateLimitFilter rateLimitFilter, SecurityHeadersFilter securityHeadersFilter) throws Exception {
        /*
         * CSRF Tradeoff Documentation:
         * - CSRF protection is disabled because auth uses Bearer tokens (not form-based).
         * - Refresh tokens are stored in httpOnly cookies scoped to /api/v1/auth with SameSite=Lax.
         * - For modern SPAs, Bearer token + SameSite=Lax provides adequate protection.
         * - If form-based endpoints are added, re-enable CSRF.
         */
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                // Public read endpoints — no token required
                .requestMatchers(HttpMethod.GET, "/api/v1/pincodes/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/neighborhoods").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/neighborhoods/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/neighborhoods/*/members").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/posts").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/posts/*").permitAll()
                // Everything else requires authentication
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(jwtDecoder()))
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(jwtAccessDeniedHandler))
            .addFilterBefore(contentCachingFilter, ExceptionTranslationFilter.class)
            .addFilterBefore(rateLimitFilter, ExceptionTranslationFilter.class)
            .addFilterBefore(securityHeadersFilter, ExceptionTranslationFilter.class);

        return http.build();
    }
}
