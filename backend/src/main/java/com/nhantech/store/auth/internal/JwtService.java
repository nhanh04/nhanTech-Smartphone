package com.nhantech.store.auth.internal;

import com.nhantech.store.user.UserAuthView;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class JwtService {

    private final SecretKey signingKey;
    private final long accessExpirationSeconds;
    private final long refreshExpirationSeconds;

    JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.access-expiration-seconds:900}") long accessExpirationSeconds,
        @Value("${app.jwt.refresh-expiration-seconds:604800}") long refreshExpirationSeconds
    ) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationSeconds = accessExpirationSeconds;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    String generateAccessToken(UserAuthView user) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(accessExpirationSeconds);
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(String.valueOf(user.id()))
            .claim("email", user.email())
            .claim("roles", user.roles())
            .claim("permissions", user.permissions())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(signingKey)
            .compact();
    }

    Optional<Long> extractUserId(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            return Optional.of(Long.parseLong(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    long getAccessExpirationSeconds() {
        return accessExpirationSeconds;
    }

    long getRefreshExpirationSeconds() {
        return refreshExpirationSeconds;
    }
}
