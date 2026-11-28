package com.harsh.policy.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Rejects any {@code /api/**} request that does not carry the shared secret the
 * API Gateway stamps onto requests it forwards. This prevents a client (or any
 * other network participant) from reaching this service directly and spoofing
 * identity headers such as {@code X-User-Id} that the gateway normally sets
 * after verifying the caller's JWT.
 */
@Slf4j
@Component
public class InternalServiceAuthFilter extends OncePerRequestFilter {

    private static final String HEADER_INTERNAL_SECRET = "X-Internal-Gateway-Secret";

    @Value("${internal.service.secret}")
    private String expectedSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (path != null && path.startsWith("/api/") && !isAuthorized(request)) {
            log.warn("Rejected request to {} missing/invalid internal gateway secret", path);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Forbidden\",\"message\":\"Missing or invalid internal service credentials\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAuthorized(HttpServletRequest request) {
        String provided = request.getHeader(HEADER_INTERNAL_SECRET);
        if (provided == null) {
            return false;
        }
        byte[] providedBytes = provided.getBytes(StandardCharsets.UTF_8);
        byte[] expectedBytes = expectedSecret.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(providedBytes, expectedBytes);
    }
}
