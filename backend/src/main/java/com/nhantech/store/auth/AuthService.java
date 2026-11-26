package com.nhantech.store.auth;

import com.nhantech.store.auth.AuthDtos.AuthTokenResponse;
import com.nhantech.store.auth.AuthDtos.EmailOnlyRequest;
import com.nhantech.store.auth.AuthDtos.LoginRequest;
import com.nhantech.store.auth.AuthDtos.LogoutRequest;
import com.nhantech.store.auth.AuthDtos.RefreshTokenRequest;
import com.nhantech.store.auth.AuthDtos.RegisterRequest;
import com.nhantech.store.auth.AuthDtos.RegisterResponse;
import com.nhantech.store.auth.AuthDtos.ResetPasswordRequest;
import com.nhantech.store.auth.AuthDtos.VerifyEmailRequest;

public interface AuthService {

    RegisterResponse register(RegisterRequest request, String clientIp);

    void verifyEmail(VerifyEmailRequest request, String clientIp);

    void resendVerificationOtp(EmailOnlyRequest request, String clientIp);

    AuthTokenResponse login(LoginRequest request, String clientIp, String userAgent);

    AuthTokenResponse refresh(RefreshTokenRequest request, String clientIp, String userAgent);

    void logout(LogoutRequest request, String clientIp);

    void forgotPassword(EmailOnlyRequest request, String clientIp);

    void resetPassword(ResetPasswordRequest request, String clientIp);
}
