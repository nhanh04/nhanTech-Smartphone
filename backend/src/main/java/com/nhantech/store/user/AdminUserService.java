package com.nhantech.store.user;

import com.nhantech.store.common.api.PageResponse;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;

public interface AdminUserService {

    PageResponse<UserSummaryDto> listUsers(String keyword, UserStatus status, String roleCode, Pageable pageable);

    UserSummaryDto getUser(Long targetUserId);

    UserSummaryDto createUser(CreateAdminUserRequest request, String clientIp);

    UserSummaryDto updateUserStatus(Long targetUserId, UserStatus newStatus, String reason, String clientIp);

    UserSummaryDto updateUserRoles(Long targetUserId, Set<String> roleCodes, String clientIp);

    List<RoleDto> listRoles();
}
