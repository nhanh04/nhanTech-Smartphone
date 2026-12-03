package com.nhantech.store.auth.internal;

import com.nhantech.store.user.UserLockedEvent;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseCookie;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class SessionService {

    private final UserSessionRepository sessionRepository;
    private final String cookieName;
    private final long expirationSeconds;
    private final boolean cookieSecure;
    private final String sameSite;

    SessionService(
        UserSessionRepository sessionRepository,
        @Value("${app.session.cookie-name:NHANTECH_SESSION}") String cookieName,
        @Value("${app.session.expiration-seconds:604800}") long expirationSeconds,
        @Value("${app.session.cookie-secure:false}") boolean cookieSecure,
        @Value("${app.session.same-site:Lax}") String sameSite
    ) {
        this.sessionRepository = sessionRepository;
        this.cookieName = cookieName;
        this.expirationSeconds = expirationSeconds;
        this.cookieSecure = cookieSecure;
        this.sameSite = sameSite;
    }

    @Transactional
    CreatedSession createSession(Long userId, String ipAddress, String userAgent) {
        String rawSessionToken = TokenHashUtils.generateOpaqueToken();
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationSeconds);

        UserSessionEntity entity = new UserSessionEntity();
        entity.setUserId(userId);
        entity.setSessionHash(TokenHashUtils.sha256Hex(rawSessionToken));
        entity.setExpiresAt(expiresAt);
        entity.setLastAccessedAt(now);
        entity.setIpAddress(ipAddress);
        entity.setUserAgent(truncate(userAgent, 255));
        sessionRepository.save(entity);

        String setCookieHeader = buildCookie(rawSessionToken, expirationSeconds).toString();
        return new CreatedSession(expiresAt, setCookieHeader);
    }

    @Transactional(readOnly = true)
    Optional<UserSessionEntity> findActiveSession(String rawSessionToken) {
        if (!StringUtils.hasText(rawSessionToken)) {
            return Optional.empty();
        }
        String hash = TokenHashUtils.sha256Hex(rawSessionToken.trim());
        Instant now = Instant.now();
        return sessionRepository.findBySessionHash(hash)
            .filter(session -> session.getRevokedAt() == null && session.getExpiresAt().isAfter(now));
    }

    @Transactional
    Optional<Long> revokeSession(String rawSessionToken) {
        if (!StringUtils.hasText(rawSessionToken)) {
            return Optional.empty();
        }
        String hash = TokenHashUtils.sha256Hex(rawSessionToken.trim());
        return sessionRepository.findBySessionHash(hash).map(session -> {
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(Instant.now());
                sessionRepository.save(session);
            }
            return session.getUserId();
        });
    }

    @Transactional
    void revokeSessionById(Long sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(Instant.now());
                sessionRepository.save(session);
            }
        });
    }

    @Transactional
    void revokeAllForUser(Long userId) {
        sessionRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    @EventListener
    @Transactional
    void onUserLocked(UserLockedEvent event) {
        revokeAllForUser(event.userId());
    }

    @Scheduled(fixedDelayString = "${app.session.cleanup-interval-ms:3600000}")
    @Transactional
    void purgeStaleSessions() {
        sessionRepository.deleteStaleSessionsBefore(Instant.now().minus(7, ChronoUnit.DAYS));
    }

    String buildClearCookieHeader() {
        return buildCookie("", 0).toString();
    }

    Optional<String> extractSessionToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && StringUtils.hasText(cookie.getValue())) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    String getCookieName() {
        return cookieName;
    }

    private ResponseCookie buildCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(cookieName, value)
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite(sameSite)
            .path("/")
            .maxAge(maxAgeSeconds)
            .build();
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) {
            return val;
        }
        return val.substring(0, maxLen);
    }

    record CreatedSession(Instant expiresAt, String setCookieHeader) {
    }
}
