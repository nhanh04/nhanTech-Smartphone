package com.nhantech.store.common.security;

import java.util.Set;

/**
 * Authenticated user principal stored in Spring Security context.
 */
public record AuthPrincipal(
    Long userId,
    String email,
    String fullName,
    Set<String> roles,
    Set<String> permissions
) {
}
