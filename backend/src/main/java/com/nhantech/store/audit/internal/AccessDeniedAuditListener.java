package com.nhantech.store.audit.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.common.security.AccessDeniedAuditEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class AccessDeniedAuditListener {

    private final AuditService auditService;

    AccessDeniedAuditListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    void onAccessDenied(AccessDeniedAuditEvent event) {
        auditService.record(AuditCommand.failure(
            event.actorUserId(),
            event.actorEmail(),
            "ACCESS_DENIED",
            "ENDPOINT",
            event.requestPath(),
            "Denied " + event.method() + " " + event.requestPath(),
            event.ipAddress()
        ));
    }
}
