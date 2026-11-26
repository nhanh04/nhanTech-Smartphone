package com.nhantech.store.audit;

import java.time.Instant;

/**
 * Public DTO representing a stored audit log entry.
 */
public record AuditLogDto(
    Long id,
    Long actorUserId,
    String actorEmail,
    String action,
    String targetType,
    String targetId,
    String outcome,
    String details,
    String ipAddress,
    String correlationId,
    Instant createdAt
) {
}
