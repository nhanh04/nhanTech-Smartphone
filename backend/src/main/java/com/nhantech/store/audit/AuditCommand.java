package com.nhantech.store.audit;

/**
 * Input command to record an auditable business or security action.
 */
public record AuditCommand(
    Long actorUserId,
    String actorEmail,
    String action,
    String targetType,
    String targetId,
    String outcome,
    String details,
    String ipAddress
) {
    public static AuditCommand success(
        Long actorUserId,
        String actorEmail,
        String action,
        String targetType,
        String targetId,
        String details,
        String ipAddress
    ) {
        return new AuditCommand(actorUserId, actorEmail, action, targetType, targetId, "SUCCESS", details, ipAddress);
    }

    public static AuditCommand failure(
        Long actorUserId,
        String actorEmail,
        String action,
        String targetType,
        String targetId,
        String details,
        String ipAddress
    ) {
        return new AuditCommand(actorUserId, actorEmail, action, targetType, targetId, "FAILURE", details, ipAddress);
    }
}
