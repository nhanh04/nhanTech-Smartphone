package com.nhantech.store.auth.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.auth.AuthDtos.AuthTokenResponse;
import com.nhantech.store.auth.AuthDtos.EmailOnlyRequest;
import com.nhantech.store.auth.AuthDtos.LoginRequest;
import com.nhantech.store.auth.AuthDtos.LogoutRequest;
import com.nhantech.store.auth.AuthDtos.RefreshTokenRequest;
import com.nhantech.store.auth.AuthDtos.RegisterRequest;
import com.nhantech.store.auth.AuthDtos.RegisterResponse;
import com.nhantech.store.auth.AuthDtos.ResetPasswordRequest;
import com.nhantech.store.auth.AuthDtos.VerifyEmailRequest;
import com.nhantech.store.auth.AuthService;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.user.UserAccessService;
import com.nhantech.store.user.UserAuthView;
import com.nhantech.store.user.UserProfileService;
import com.nhantech.store.user.UserStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class AuthServiceImpl implements AuthService {

    private final UserAccessService userAccessService;
    private final UserProfileService userProfileService;
    private final EmailOtpRepository emailOtpRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;
    private final EmailNotificationService emailNotificationService;
    private final AuditService auditService;
    private final int otpExpirationMinutes;
    private final int otpMaxAttempts;
    private final long resendCooldownSeconds;

    AuthServiceImpl(
        UserAccessService userAccessService,
        UserProfileService userProfileService,
        EmailOtpRepository emailOtpRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        RateLimitService rateLimitService,
        EmailNotificationService emailNotificationService,
        AuditService auditService,
        @Value("${app.otp.expiration-minutes:10}") int otpExpirationMinutes,
        @Value("${app.otp.max-attempts:5}") int otpMaxAttempts,
        @Value("${app.otp.resend-cooldown-seconds:60}") long resendCooldownSeconds
    ) {
        this.userAccessService = userAccessService;
        this.userProfileService = userProfileService;
        this.emailOtpRepository = emailOtpRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
        this.emailNotificationService = emailNotificationService;
        this.auditService = auditService;
        this.otpExpirationMinutes = otpExpirationMinutes;
        this.otpMaxAttempts = otpMaxAttempts;
        this.resendCooldownSeconds = resendCooldownSeconds;
    }

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        rateLimitService.checkAndRecordOtpRequest(clientIp, email);

        String hashedPassword = passwordEncoder.encode(request.password());
        UserAuthView user = userAccessService.createCustomerUser(
            email,
            hashedPassword,
            request.fullName(),
            request.phone()
        );

        issueOtpAndSend(user.id(), user.email(), user.fullName(), OtpPurpose.EMAIL_VERIFICATION);

        auditService.record(AuditCommand.success(
            user.id(),
            user.email(),
            "USER_REGISTERED",
            "USER",
            String.valueOf(user.id()),
            "Customer account registered (PENDING_VERIFICATION)",
            clientIp
        ));

        return new RegisterResponse(
            user.id(),
            user.email(),
            user.status().name(),
            otpExpirationMinutes
        );
    }

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void verifyEmail(VerifyEmailRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        EmailOtpEntity otp = validateAndConsumeOtp(email, request.otp(), OtpPurpose.EMAIL_VERIFICATION);

        userAccessService.markEmailVerified(otp.getUserId());
        auditService.record(AuditCommand.success(
            otp.getUserId(),
            email,
            "EMAIL_VERIFIED",
            "USER",
            String.valueOf(otp.getUserId()),
            "Verified email via 6-digit OTP",
            clientIp
        ));
    }

    @Override
    @Transactional
    public void resendVerificationOtp(EmailOnlyRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        rateLimitService.checkAndRecordOtpRequest(clientIp, email);

        UserAuthView user = userAccessService.findAuthByEmail(email)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài khoản với email này"));

        if (user.emailVerified()) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Email đã được xác minh trước đó");
        }

        enforceCooldown(email, OtpPurpose.EMAIL_VERIFICATION);
        issueOtpAndSend(user.id(), user.email(), user.fullName(), OtpPurpose.EMAIL_VERIFICATION);
    }

    @Override
    @Transactional
    public AuthTokenResponse login(LoginRequest request, String clientIp, String userAgent) {
        String email = normalizeEmail(request.email());
        rateLimitService.checkLoginAllowed(clientIp, email);

        UserAuthView user = userAccessService.findAuthByEmail(email).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.passwordHash())) {
            rateLimitService.recordLoginFailure(clientIp, email);
            auditService.record(AuditCommand.failure(
                user != null ? user.id() : null,
                email,
                "LOGIN_FAILED",
                "AUTH",
                email,
                "Invalid email or password",
                clientIp
            ));
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (user.status() == UserStatus.LOCKED) {
            auditService.record(AuditCommand.failure(
                user.id(),
                user.email(),
                "LOGIN_BLOCKED_LOCKED",
                "AUTH",
                String.valueOf(user.id()),
                "Attempted login on locked account",
                clientIp
            ));
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }

        if (!user.emailVerified() || user.status() == UserStatus.PENDING_VERIFICATION) {
            throw new AppException(
                ErrorCode.ACCOUNT_NOT_VERIFIED,
                "Tài khoản chưa xác minh email. Vui lòng nhập mã OTP đã gửi tới email của bạn."
            );
        }

        rateLimitService.resetLoginFailures(clientIp, email);
        AuthTokenResponse response = issueSessionTokens(user, clientIp, userAgent);

        auditService.record(AuditCommand.success(
            user.id(),
            user.email(),
            "LOGIN_SUCCESS",
            "AUTH",
            String.valueOf(user.id()),
            "User logged in successfully",
            clientIp
        ));
        return response;
    }

    @Override
    @Transactional
    public AuthTokenResponse refresh(RefreshTokenRequest request, String clientIp, String userAgent) {
        String tokenHash = TokenHashUtils.sha256Hex(request.refreshToken().trim());
        RefreshTokenEntity existing = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new AppException(ErrorCode.INVALID_TOKEN));

        Instant now = Instant.now();
        if (existing.getRevokedAt() != null || existing.getExpiresAt().isBefore(now)) {
            throw new AppException(ErrorCode.INVALID_TOKEN);
        }

        UserAuthView user = userAccessService.findAuthById(existing.getUserId())
            .orElseThrow(() -> new AppException(ErrorCode.INVALID_TOKEN));

        if (user.status() != UserStatus.ACTIVE) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new AppException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản không ở trạng thái hoạt động");
        }

        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);
        return issueSessionTokens(user, clientIp, userAgent);
    }

    @Override
    @Transactional
    public void logout(LogoutRequest request, String clientIp) {
        if (request == null || !StringUtils.hasText(request.refreshToken())) {
            return;
        }
        String tokenHash = TokenHashUtils.sha256Hex(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
                auditService.record(AuditCommand.success(
                    token.getUserId(),
                    null,
                    "LOGOUT",
                    "AUTH",
                    String.valueOf(token.getUserId()),
                    "Revoked refresh session",
                    clientIp
                ));
            }
        });
    }

    @Override
    @Transactional
    public void forgotPassword(EmailOnlyRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        rateLimitService.checkAndRecordOtpRequest(clientIp, email);

        userAccessService.findAuthByEmail(email).ifPresent(user -> {
            if (user.status() == UserStatus.LOCKED) {
                return;
            }
            enforceCooldown(email, OtpPurpose.PASSWORD_RESET);
            issueOtpAndSend(user.id(), user.email(), user.fullName(), OtpPurpose.PASSWORD_RESET);
            auditService.record(AuditCommand.success(
                user.id(),
                user.email(),
                "PASSWORD_RESET_REQUESTED",
                "AUTH",
                String.valueOf(user.id()),
                "Issued password reset OTP",
                clientIp
            ));
        });
    }

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public void resetPassword(ResetPasswordRequest request, String clientIp) {
        String email = normalizeEmail(request.email());
        rateLimitService.checkAndRecordOtpRequest(clientIp, email);

        EmailOtpEntity otp = validateAndConsumeOtp(email, request.otp(), OtpPurpose.PASSWORD_RESET);
        String newHash = passwordEncoder.encode(request.newPassword());

        userAccessService.updatePasswordHash(otp.getUserId(), newHash);
        refreshTokenRepository.revokeAllActiveByUserId(otp.getUserId(), Instant.now());

        auditService.record(AuditCommand.success(
            otp.getUserId(),
            email,
            "PASSWORD_RESET_SUCCESS",
            "USER",
            String.valueOf(otp.getUserId()),
            "Password reset via single-use OTP and existing sessions revoked",
            clientIp
        ));
    }

    private AuthTokenResponse issueSessionTokens(UserAuthView user, String clientIp, String userAgent) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = TokenHashUtils.generateOpaqueToken();

        RefreshTokenEntity refreshEntity = new RefreshTokenEntity();
        refreshEntity.setUserId(user.id());
        refreshEntity.setTokenHash(TokenHashUtils.sha256Hex(rawRefreshToken));
        refreshEntity.setExpiresAt(Instant.now().plusSeconds(jwtService.getRefreshExpirationSeconds()));
        refreshEntity.setIpAddress(clientIp);
        refreshEntity.setUserAgent(truncate(userAgent, 255));
        refreshTokenRepository.save(refreshEntity);

        return new AuthTokenResponse(
            "Bearer",
            accessToken,
            jwtService.getAccessExpirationSeconds(),
            rawRefreshToken,
            jwtService.getRefreshExpirationSeconds(),
            userProfileService.getMyProfile(user.id())
        );
    }

    private void issueOtpAndSend(Long userId, String email, String fullName, OtpPurpose purpose) {
        Instant now = Instant.now();
        emailOtpRepository.invalidateActiveOtps(email, purpose, now);

        String otpCode = TokenHashUtils.generateSixDigitOtp();
        EmailOtpEntity entity = new EmailOtpEntity();
        entity.setUserId(userId);
        entity.setEmail(email);
        entity.setPurpose(purpose);
        entity.setOtpHash(hashOtp(email, purpose, otpCode));
        entity.setExpiresAt(now.plus(otpExpirationMinutes, ChronoUnit.MINUTES));
        entity.setAttempts(0);
        entity.setMaxAttempts(otpMaxAttempts);
        emailOtpRepository.save(entity);

        emailNotificationService.sendOtpEmail(email, fullName, otpCode, purpose);
    }

    private EmailOtpEntity validateAndConsumeOtp(String email, String rawOtp, OtpPurpose purpose) {
        EmailOtpEntity otp = emailOtpRepository
            .findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(email, purpose)
            .orElseThrow(() -> new AppException(ErrorCode.INVALID_OTP));

        Instant now = Instant.now();
        if (otp.getExpiresAt().isBefore(now)) {
            throw new AppException(ErrorCode.OTP_EXPIRED);
        }

        if (otp.getAttempts() >= otp.getMaxAttempts()) {
            throw new AppException(ErrorCode.OTP_MAX_ATTEMPTS);
        }

        String expectedHash = hashOtp(email, purpose, rawOtp.trim());
        if (!TokenHashUtils.constantTimeEquals(otp.getOtpHash(), expectedHash)) {
            otp.setAttempts(otp.getAttempts() + 1);
            emailOtpRepository.save(otp);
            if (otp.getAttempts() >= otp.getMaxAttempts()) {
                throw new AppException(ErrorCode.OTP_MAX_ATTEMPTS);
            }
            throw new AppException(ErrorCode.INVALID_OTP);
        }

        otp.setUsedAt(now);
        return emailOtpRepository.save(otp);
    }

    private void enforceCooldown(String email, OtpPurpose purpose) {
        if (resendCooldownSeconds <= 0) {
            return;
        }
        emailOtpRepository
            .findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(email, purpose)
            .ifPresent(latest -> {
                Instant allowedAt = latest.getCreatedAt().plusSeconds(resendCooldownSeconds);
                if (Instant.now().isBefore(allowedAt)) {
                    throw new AppException(
                        ErrorCode.RATE_LIMITED,
                        "Vui lòng đợi ít giây trước khi yêu cầu gửi lại mã OTP"
                    );
                }
            });
    }

    private String hashOtp(String email, OtpPurpose purpose, String otpCode) {
        return TokenHashUtils.sha256Hex(email + "|" + purpose.name() + "|" + otpCode);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) {
            return val;
        }
        return val.substring(0, maxLen);
    }
}
