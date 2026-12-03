package com.nhantech.store.user;

/**
 * Domain event published when an account is locked so active sessions can be revoked immediately.
 */
public record UserLockedEvent(Long userId, String email, String reason) {
}
