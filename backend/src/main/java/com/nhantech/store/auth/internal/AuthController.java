package com.nhantech.store.auth.internal;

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
import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.user.UserProfileDto;
import com.nhantech.store.user.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Đăng ký, xác minh OTP, đăng nhập, đăng xuất và đặt lại mật khẩu")
class AuthController {

    private final AuthService authService;
    private final UserProfileService userProfileService;

    AuthController(AuthService authService, UserProfileService userProfileService) {
        this.authService = authService;
        this.userProfileService = userProfileService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Đăng ký tài khoản khách hàng (UC-01)")
    public ApiResponse<RegisterResponse> register(
        @Valid @RequestBody RegisterRequest request,
        HttpServletRequest httpRequest
    ) {
        RegisterResponse data = authService.register(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Đăng ký thành công. Vui lòng kiểm tra email để nhập mã OTP xác minh.", data);
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Xác minh email bằng mã OTP 6 chữ số (UC-01)")
    public ApiResponse<Void> verifyEmail(
        @Valid @RequestBody VerifyEmailRequest request,
        HttpServletRequest httpRequest
    ) {
        authService.verifyEmail(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Xác minh email thành công. Bạn có thể đăng nhập ngay bây giờ.", null);
    }

    @PostMapping("/resend-verification-otp")
    @Operation(summary = "Gửi lại mã OTP xác minh email")
    public ApiResponse<Void> resendOtp(
        @Valid @RequestBody EmailOnlyRequest request,
        HttpServletRequest httpRequest
    ) {
        authService.resendVerificationOtp(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Đã gửi lại mã OTP xác minh tới email của bạn.", null);
    }

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập và nhận cặp JWT Access/Refresh Token (UC-02)")
    public ApiResponse<AuthTokenResponse> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest httpRequest
    ) {
        AuthTokenResponse tokens = authService.login(
            request,
            httpRequest.getRemoteAddr(),
            httpRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        return ApiResponse.ok("Đăng nhập thành công", tokens);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Làm mới Access Token bằng Refresh Token")
    public ApiResponse<AuthTokenResponse> refresh(
        @Valid @RequestBody RefreshTokenRequest request,
        HttpServletRequest httpRequest
    ) {
        AuthTokenResponse tokens = authService.refresh(
            request,
            httpRequest.getRemoteAddr(),
            httpRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        return ApiResponse.ok("Làm mới phiên đăng nhập thành công", tokens);
    }

    @PostMapping("/logout")
    @Operation(summary = "Đăng xuất và thu hồi Refresh Token (UC-02)")
    public ApiResponse<Void> logout(
        @RequestBody(required = false) LogoutRequest request,
        HttpServletRequest httpRequest
    ) {
        authService.logout(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Đăng xuất thành công", null);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Gửi mã OTP đặt lại mật khẩu (UC-03)")
    public ApiResponse<Void> forgotPassword(
        @Valid @RequestBody EmailOnlyRequest request,
        HttpServletRequest httpRequest
    ) {
        authService.forgotPassword(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Nếu email tồn tại trong hệ thống, mã đặt lại mật khẩu đã được gửi.", null);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Đặt lại mật khẩu mới bằng OTP dùng một lần (UC-03)")
    public ApiResponse<Void> resetPassword(
        @Valid @RequestBody ResetPasswordRequest request,
        HttpServletRequest httpRequest
    ) {
        authService.resetPassword(request, httpRequest.getRemoteAddr());
        return ApiResponse.ok("Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại.", null);
    }

    @GetMapping("/me")
    @Operation(summary = "Lấy thông tin tài khoản hiện tại")
    public ApiResponse<UserProfileDto> me() {
        return ApiResponse.ok(userProfileService.getMyProfile(SecurityUtils.requireUserId()));
    }
}
