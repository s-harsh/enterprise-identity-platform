package com.harsh.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                // Authorization for /api/** routes is enforced by the per-route JwtAuthFilter
                // gateway filter (JWT signature/expiry + Redis blacklist check), not here —
                // this chain has no authentication mechanism wired up, so anyExchange().authenticated()
                // would reject every request unconditionally.
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/api/auth/**").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        .anyExchange().permitAll()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            exchange.getResponse().getHeaders()
                                    .set("Content-Type", "application/json");
                            var body = exchange.getResponse().bufferFactory()
                                    .wrap("{\"error\":\"Unauthorized\",\"message\":\"JWT token required\"}".getBytes());
                            return exchange.getResponse().writeWith(
                                    reactor.core.publisher.Mono.just(body));
                        })
                )
                .build();
    }
}