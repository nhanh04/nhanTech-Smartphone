package com.nhantech.store.user.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.user.UserProfileDto;
import com.nhantech.store.user.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@Tag(name = "User Profile", description = "Hồ sơ cá nhân người dùng")
class UserProfileController {

    private final UserProfileService userProfileService;

    UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping
    @Operation(summary = "Xem hồ sơ cá nhân hiện tại")
    public ApiResponse<UserProfileDto> getMyProfile() {
        return ApiResponse.ok(userProfileService.getMyProfile(SecurityUtils.requireUserId()));
    }

    @PutMapping
    @Operation(summary = "Cập nhật hồ sơ cá nhân")
    public ApiResponse<UserProfileDto> updateMyProfile(@Valid @RequestBody UpdateProfilePayload payload) {
        return ApiResponse.ok(
            "Cập nhật hồ sơ thành công",
            userProfileService.updateMyProfile(SecurityUtils.requireUserId(), payload.fullName(), payload.phone())
        );
    }

    record UpdateProfilePayload(
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 150, message = "Họ tên tối đa 150 ký tự")
        String fullName,
        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
        @Pattern(regexp = "^[0-9+()\\-\\s]{8,20}$", message = "Số điện thoại không hợp lệ")
        String phone
    ) {
    }
}
