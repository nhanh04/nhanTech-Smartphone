package com.nhantech.store.audit.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditLogDto;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.common.api.CorrelationIdFilter;
import com.nhantech.store.common.api.PageResponse;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    AuditServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditCommand command) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setActorUserId(command.actorUserId());
        entity.setActorEmail(command.actorEmail());
        entity.setAction(command.action());
        entity.setTargetType(command.targetType());
        entity.setTargetId(command.targetId());
        entity.setOutcome(command.outcome());
        entity.setDetails(command.details());
        entity.setIpAddress(command.ipAddress());
        entity.setCorrelationId(MDC.get(CorrelationIdFilter.MDC_KEY));
        auditLogRepository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> findLogs(String action, Pageable pageable) {
        Page<AuditLogEntity> page = StringUtils.hasText(action)
            ? auditLogRepository.findByActionIgnoreCaseOrderByCreatedAtDesc(action.trim(), pageable)
            : auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);

        return PageResponse.from(page.map(this::toDto));
    }

    private AuditLogDto toDto(AuditLogEntity entity) {
        return new AuditLogDto(
            entity.getId(),
            entity.getActorUserId(),
            entity.getActorEmail(),
            entity.getAction(),
            entity.getTargetType(),
            entity.getTargetId(),
            entity.getOutcome(),
            entity.getDetails(),
            entity.getIpAddress(),
            entity.getCorrelationId(),
            entity.getCreatedAt()
        );
    }
}
