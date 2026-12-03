package com.nhantech.store.user.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.user.AdminUserService;
import com.nhantech.store.user.CreateAdminUserRequest;
import com.nhantech.store.user.RoleDto;
import com.nhantech.store.user.UserStatus;
import com.nhantech.store.user.UserSummaryDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Users & Roles", description = "Quản trị người dùng, nhân viên và vai trò (UC-18, UC-19)")
class AdminUserController {

    private final AdminUserService adminUserService;

    AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users")
    @Operation(summary = "Danh sách người dùng (lọc theo từ khóa, trạng thái, vai trò)")
    public ApiResponse<PageResponse<UserSummaryDto>> listUsers(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) UserStatus status,
        @RequestParam(required = false) String role,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        return ApiResponse.ok(adminUserService.listUsers(
            keyword,
            status,
            role,
            PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Chi tiết tài khoản người dùng")
    public ApiResponse<UserSummaryDto> getUser(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.getUser(id));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Tạo tài khoản nhân viên / người dùng nội bộ (UC-19)")
    public ApiResponse<UserSummaryDto> createUser(
        @Valid @RequestBody CreateAdminUserRequest payload,
        HttpServletRequest request
    ) {
        return ApiResponse.ok(
            "Tạo tài khoản thành công",
            adminUserService.createUser(payload, request.getRemoteAddr())
        );
    }

    @PatchMapping("/users/{id}/status")
    @Operation(summary = "Cập nhật trạng thái (khóa/mở khóa) người dùng (UC-18)")
    public ApiResponse<UserSummaryDto> updateUserStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateStatusPayload payload,
        HttpServletRequest request
    ) {
        return ApiResponse.ok(
            "Cập nhật trạng thái tài khoản thành công",
            adminUserService.updateUserStatus(id, payload.status(), payload.reason(), request.getRemoteAddr())
        );
    }

    @PutMapping("/users/{id}/roles")
    @Operation(summary = "Cập nhật vai trò duy nhất cho người dùng (UC-19)")
    public ApiResponse<UserSummaryDto> updateUserRoles(
        @PathVariable Long id,
        @Valid @RequestBody UpdateRolesPayload payload,
        HttpServletRequest request
    ) {
        return ApiResponse.ok(
            "Cập nhật vai trò thành công",
            adminUserService.updateUserRoles(id, payload.roles(), request.getRemoteAddr())
        );
    }

    @GetMapping("/roles")
    @Operation(summary = "Danh sách vai trò")
    public ApiResponse<List<RoleDto>> listRoles() {
        return ApiResponse.ok(adminUserService.listRoles());
    }

    record UpdateStatusPayload(
        @NotNull(message = "Trạng thái không được để trống")
        UserStatus status,
        String reason
    ) {
    }

    record UpdateRolesPayload(
        @NotEmpty(message = "Vui lòng chọn vai trò")
        @Size(min = 1, max = 1, message = "Mỗi tài khoản chỉ được gán đúng 1 vai trò")
        Set<String> roles
    ) {
    }
}
