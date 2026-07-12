package com.harsh.audit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration for the Audit Service.
 *
 * This is an internal service that sits behind the API gateway, which is
 * responsible for authentication and authorisation. Therefore:
 *   - Sessions are stateless (no HTTP session created).
 *   - CSRF protection is disabled (stateless REST service).
 *   - Actuator, API docs, and Swagger UI are publicly accessible for
 *     infrastructure tooling and development convenience.
 *   - All audit API endpoints are permitted because the gateway enforces
 *     access control before requests reach this service.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/actuator/**",
                    "/api-docs/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()
                // Internal service — gateway handles auth; permit all audit endpoints
                .anyRequest().permitAll()
            );

        return http.build();
    }
}
