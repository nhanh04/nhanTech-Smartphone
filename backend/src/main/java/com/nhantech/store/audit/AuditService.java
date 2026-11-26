package com.nhantech.store.audit;

import com.nhantech.store.common.api.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Public Audit API shared across all modules.
 */
public interface AuditService {

    void record(AuditCommand command);

    PageResponse<AuditLogDto> findLogs(String action, Pageable pageable);
}
