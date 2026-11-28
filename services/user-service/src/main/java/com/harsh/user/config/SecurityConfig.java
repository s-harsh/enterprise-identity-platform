package com.harsh.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Security configuration for the User Service.
     *
     * Authentication and authorization are enforced by the API Gateway, which validates
     * JWT tokens and forwards the authenticated user identity via the X-User-Id header.
     * This service trusts the gateway for user identity, but does NOT blindly trust the
     * network: {@link InternalServiceAuthFilter} rejects any /api/** request that does not
     * carry the shared secret the gateway stamps onto requests it forwards, so a client that
     * reaches this service directly (bypassing the gateway) cannot spoof X-User-Id.
     *
     * Infrastructure endpoints (/actuator, /api-docs, /swagger-ui) are also open so
     * that health checks and service discovery work without credentials.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                     InternalServiceAuthFilter internalServiceAuthFilter) throws Exception {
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
                )
                .addFilterBefore(internalServiceAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
