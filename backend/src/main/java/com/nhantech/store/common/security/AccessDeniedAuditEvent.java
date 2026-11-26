package com.nhantech.store.common.security;

/**
 * Domain event published whenever an authenticated or anonymous actor is denied access (403).
 */
public record AccessDeniedAuditEvent(
    Long actorUserId,
    String actorEmail,
    String requestPath,
    String method,
    String ipAddress
) {
}
