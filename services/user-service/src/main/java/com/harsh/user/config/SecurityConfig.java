package com.harsh.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Security configuration for the User Service.
     *
     * Authentication and authorization are enforced by the API Gateway, which validates
     * JWT tokens and forwards the authenticated user identity via the X-User-Id header.
     * This service trusts the gateway and permits all traffic on /api/users/** without
     * re-validating tokens — reducing latency and avoiding duplicate key management.
     *
     * Infrastructure endpoints (/actuator, /api-docs, /swagger-ui) are also open so
     * that health checks and service discovery work without credentials.
     */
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
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api/users/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
