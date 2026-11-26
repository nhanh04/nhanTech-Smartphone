package com.nhantech.store.user;

import java.time.Instant;
import java.util.Set;

public record UserProfileDto(
    Long id,
    String email,
    String fullName,
    String phone,
    UserStatus status,
    boolean emailVerified,
    Set<String> roles,
    Set<String> permissions,
    Instant createdAt
) {
}
