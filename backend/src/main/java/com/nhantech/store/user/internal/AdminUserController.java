package com.nhantech.store.user.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.security.PermissionConstants;
import com.nhantech.store.user.AdminUserService;
import com.nhantech.store.user.PermissionDto;
import com.nhantech.store.user.RoleDto;
import com.nhantech.store.user.UserStatus;
import com.nhantech.store.user.UserSummaryDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin RBAC & Users", description = "Quản trị người dùng và phân quyền RBAC")
class AdminUserController {

    private final AdminUserService adminUserService;

    AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('" + PermissionConstants.USER_READ + "')")
    @Operation(summary = "Danh sách người dùng")
    public ApiResponse<PageResponse<UserSummaryDto>> listUsers(
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        return ApiResponse.ok(adminUserService.listUsers(keyword, PageRequest.of(safePage, safeSize)));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('" + PermissionConstants.USER_WRITE + "')")
    @Operation(summary = "Cập nhật trạng thái (khóa/mở khóa) người dùng")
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
    @PreAuthorize("hasAuthority('" + PermissionConstants.ROLE_WRITE + "')")
    @Operation(summary = "Gán vai trò cho người dùng")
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
    @PreAuthorize("hasAuthority('" + PermissionConstants.ROLE_READ + "')")
    @Operation(summary = "Danh sách vai trò")
    public ApiResponse<List<RoleDto>> listRoles() {
        return ApiResponse.ok(adminUserService.listRoles());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('" + PermissionConstants.ROLE_READ + "')")
    @Operation(summary = "Danh sách quyền hạn")
    public ApiResponse<List<PermissionDto>> listPermissions() {
        return ApiResponse.ok(adminUserService.listPermissions());
    }

    record UpdateStatusPayload(
        @NotNull(message = "Trạng thái không được để trống")
        UserStatus status,
        String reason
    ) {
    }

    record UpdateRolesPayload(
        @NotEmpty(message = "Danh sách vai trò không được để trống")
        Set<String> roles
    ) {
    }
}
