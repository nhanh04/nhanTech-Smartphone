package com.nhantech.store.user;

import java.time.Instant;
import java.util.Set;

public record UserSummaryDto(
    Long id,
    String email,
    String fullName,
    String phone,
    UserStatus status,
    boolean emailVerified,
    String lockReason,
    Set<String> roles,
    Instant createdAt
) {
}
