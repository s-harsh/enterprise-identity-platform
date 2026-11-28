package com.harsh.policy.config;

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
     * Permit-all HTTP authorization is intentional (auth is enforced by the API gateway),
     * but {@link InternalServiceAuthFilter} still rejects any /api/** request that does not
     * carry the shared secret the gateway stamps onto requests it forwards — otherwise a
     * caller that reaches this service directly could spoof identity headers like X-User-Id.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                     InternalServiceAuthFilter internalServiceAuthFilter) throws Exception {
        http
            // Internal service — no CSRF needed
            .csrf(AbstractHttpConfigurer::disable)
            // Stateless: no HTTP session
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Permit all requests (auth is enforced by the API gateway / auth-service)
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .addFilterBefore(internalServiceAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
