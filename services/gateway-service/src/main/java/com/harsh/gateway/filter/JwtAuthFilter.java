package com.harsh.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
public class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_EMAIL = "X-User-Email";
    private static final String HEADER_USER_ROLES = "X-User-Roles";
    private static final String HEADER_INTERNAL_SECRET = "X-Internal-Gateway-Secret";

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${internal.service.secret}")
    private String internalServiceSecret;

    private final ReactiveStringRedisTemplate reactiveStringRedisTemplate;

    public JwtAuthFilter(ReactiveStringRedisTemplate reactiveStringRedisTemplate) {
        super(Config.class);
        this.reactiveStringRedisTemplate = reactiveStringRedisTemplate;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
                log.warn("Missing or malformed Authorization header for path: {}", request.getPath());
                return unauthorizedResponse(exchange);
            }

            String token = authHeader.substring(BEARER_PREFIX.length());

            return reactiveStringRedisTemplate.hasKey(BLACKLIST_PREFIX + token)
                    .onErrorResume(e -> {
                        log.error("Error checking token blacklist for path {}: {}", request.getPath(), e.getMessage());
                        return Mono.just(false);
                    })
                    .flatMap(blacklisted -> {
                        if (Boolean.TRUE.equals(blacklisted)) {
                            log.warn("Rejected blacklisted token for path: {}", request.getPath());
                            return unauthorizedResponse(exchange);
                        }

                        try {
                            Claims claims = parseToken(token);

                            String userId = claims.getSubject();
                            String userEmail = claims.get("email", String.class);
                            Object rolesObj = claims.get("roles");
                            String roles = rolesObj != null ? rolesObj.toString() : "";

                            ServerHttpRequest mutatedRequest = request.mutate()
                                    .header(HEADER_USER_ID, userId != null ? userId : "")
                                    .header(HEADER_USER_EMAIL, userEmail != null ? userEmail : "")
                                    .header(HEADER_USER_ROLES, roles)
                                    .header(HEADER_INTERNAL_SECRET, internalServiceSecret)
                                    .build();

                            log.debug("JWT validated for user: {}, path: {}", userId, request.getPath());
                            return chain.filter(exchange.mutate().request(mutatedRequest).build());

                        } catch (JwtException e) {
                            log.warn("Invalid JWT token for path {}: {}", request.getPath(), e.getMessage());
                            return unauthorizedResponse(exchange);
                        } catch (Exception e) {
                            log.error("Unexpected error during JWT validation for path {}: {}", request.getPath(), e.getMessage());
                            return unauthorizedResponse(exchange);
                        }
                    });
        };
    }

    private Claims parseToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.WWW_AUTHENTICATE, "Bearer realm=\"enterprise-identity-platform\"");
        return response.setComplete();
    }

    public static class Config {
        // intentionally empty — no additional configuration required
    }
}
