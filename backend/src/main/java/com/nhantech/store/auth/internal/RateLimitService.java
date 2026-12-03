package com.nhantech.store.auth.internal;

import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * In-memory sliding window rate limiter protecting login and OTP endpoints (P1-08).
 */
@Service
class RateLimitService {

    private final Map<String, Deque<Instant>> loginBuckets = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> otpBuckets = new ConcurrentHashMap<>();

    private final int loginMaxAttempts;
    private final Duration loginWindow;
    private final int otpMaxRequests;
    private final Duration otpWindow;

    RateLimitService(
        @Value("${app.rate-limit.login-max-attempts:5}") int loginMaxAttempts,
        @Value("${app.rate-limit.login-window-seconds:300}") long loginWindowSeconds,
        @Value("${app.rate-limit.otp-max-requests:5}") int otpMaxRequests,
        @Value("${app.rate-limit.otp-window-seconds:300}") long otpWindowSeconds
    ) {
        this.loginMaxAttempts = loginMaxAttempts;
        this.loginWindow = Duration.ofSeconds(loginWindowSeconds);
        this.otpMaxRequests = otpMaxRequests;
        this.otpWindow = Duration.ofSeconds(otpWindowSeconds);
    }

    void checkLoginAllowed(String ip, String email) {
        String key = buildKey("login", ip, email);
        Deque<Instant> timestamps = loginBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            pruneExpired(timestamps, loginWindow);
            if (timestamps.size() >= loginMaxAttempts) {
                throw new AppException(
                    ErrorCode.RATE_LIMITED,
                    "Quá nhiều lần đăng nhập thất bại, vui lòng thử lại sau ít phút"
                );
            }
        }
    }

    void recordLoginFailure(String ip, String email) {
        String key = buildKey("login", ip, email);
        Deque<Instant> timestamps = loginBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            pruneExpired(timestamps, loginWindow);
            timestamps.addLast(Instant.now());
        }
    }

    void resetLoginFailures(String ip, String email) {
        loginBuckets.remove(buildKey("login", ip, email));
    }

    void checkAndRecordOtpRequest(String ip, String email) {
        String key = buildKey("otp", ip, email);
        Deque<Instant> timestamps = otpBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            pruneExpired(timestamps, otpWindow);
            if (timestamps.size() >= otpMaxRequests) {
                throw new AppException(
                    ErrorCode.RATE_LIMITED,
                    "Bạn đã yêu cầu mã xác minh quá nhiều lần, vui lòng thử lại sau"
                );
            }
            timestamps.addLast(Instant.now());
        }
    }

    void clearAll() {
        loginBuckets.clear();
        otpBuckets.clear();
    }

    @Scheduled(fixedDelayString = "${app.rate-limit.cleanup-interval-ms:300000}")
    void pruneStaleBuckets() {
        cleanupBucketMap(loginBuckets, loginWindow);
        cleanupBucketMap(otpBuckets, otpWindow);
    }

    private void cleanupBucketMap(Map<String, Deque<Instant>> bucketMap, Duration window) {
        bucketMap.entrySet().removeIf(entry -> {
            Deque<Instant> timestamps = entry.getValue();
            synchronized (timestamps) {
                pruneExpired(timestamps, window);
                return timestamps.isEmpty();
            }
        });
    }

    private void pruneExpired(Deque<Instant> timestamps, Duration window) {
        Instant cutoff = Instant.now().minus(window);
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
            timestamps.removeFirst();
        }
    }

    private String buildKey(String prefix, String ip, String email) {
        String safeIp = ip == null ? "unknown" : ip.trim();
        String safeEmail = email == null ? "unknown" : email.trim().toLowerCase();
        return prefix + ":" + safeIp + ":" + safeEmail;
    }
}
