package com.nhantech.store.user;

import java.util.Set;

/**
 * Projection exposed to the Auth module without leaking internal JPA entities.
 */
public record UserAuthView(
    Long id,
    String email,
    String passwordHash,
    String fullName,
    String phone,
    UserStatus status,
    boolean emailVerified,
    Set<String> roles,
    Set<String> permissions
) {
}
