package com.nhantech.store.user;

import java.util.Set;

public record RoleDto(
    Long id,
    String code,
    String name,
    String description,
    boolean systemRole,
    Set<String> permissions
) {
}
