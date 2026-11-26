package com.nhantech.store.user;

public record PermissionDto(
    Long id,
    String code,
    String name,
    String description
) {
}
