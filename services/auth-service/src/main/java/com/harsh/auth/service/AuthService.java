package com.harsh.auth.service;

import com.harsh.auth.domain.RefreshToken;
import com.harsh.auth.domain.User;
import com.harsh.auth.dto.AuthResponse;
import com.harsh.auth.dto.LoginRequest;
import com.harsh.auth.dto.SignupRequest;
import com.harsh.auth.event.AuthEventPublisher;
import com.harsh.auth.repository.RefreshTokenRepository;
import com.harsh.auth.repository.UserRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final String BLACKLIST_PREFIX = "blacklist:";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate stringRedisTemplate;
    private final AuthEventPublisher authEventPublisher;

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered: " + request.email());
        }

        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .enabled(true)
                .mfaEnabled(false)
                .build();

        user = userRepository.save(user);
        log.info("New user registered: userId={} email={}", user.getId(), user.getEmail());

        authEventPublisher.publishUserCreated(user);

        return generateAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        if (!user.getEnabled()) {
            throw new IllegalStateException("Account is disabled");
        }

        log.info("User logged in: userId={} email={}", user.getId(), user.getEmail());
        authEventPublisher.publishUserLogin(user);

        return generateAuthResponse(user);
    }

    @Transactional
    public void logout(String accessToken, String userId) {
        try {
            Claims claims = jwtService.parseToken(accessToken);
            Date expiry = claims.getExpiration();
            long ttlMs = expiry.getTime() - System.currentTimeMillis();

            if (ttlMs > 0) {
                stringRedisTemplate.opsForValue()
                        .set(BLACKLIST_PREFIX + accessToken, "1", Duration.ofMillis(ttlMs));
                log.debug("Token blacklisted for userId={} ttlMs={}", userId, ttlMs);
            }
        } catch (Exception e) {
            log.warn("Could not parse access token during logout for userId={}: {}", userId, e.getMessage());
        }

        try {
            UUID userUuid = UUID.fromString(userId);
            int revoked = refreshTokenRepository.revokeAllByUserId(userUuid);
            log.info("Revoked {} refresh tokens for userId={}", revoked, userId);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid userId format during logout: {}", userId);
        }

        authEventPublisher.publishUserLogout(userId);
    }

    public boolean isTokenBlacklisted(String token) {
        Boolean exists = stringRedisTemplate.hasKey(BLACKLIST_PREFIX + token);
        return Boolean.TRUE.equals(exists);
    }

    private AuthResponse generateAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);

        String rawRefreshToken = UUID.randomUUID().toString();
        String tokenHash = sha256Hex(rawRefreshToken);

        long refreshExpiryMs = 604_800_000L;
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(refreshExpiryMs / 1000);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(expiresAt)
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);

        long expiresIn = jwtService.getAccessTokenExpiryMs() / 1000;
        return AuthResponse.of(accessToken, rawRefreshToken, expiresIn);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
