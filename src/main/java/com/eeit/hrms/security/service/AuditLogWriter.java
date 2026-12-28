package com.eeit.hrms.security.service;

import com.eeit.hrms.security.entity.AuditLog;
import com.eeit.hrms.security.repository.AuditLogRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 實際以 REQUIRES_NEW 獨立交易寫入 audit_logs 的底層元件。
 */
@Component
public class AuditLogWriter {

    private static final Logger log = LoggerFactory.getLogger(AuditLogWriter.class);

    private final AuditLogRepository auditLogRepository;
    private final UserAccountRepository userAccountRepository;

    public AuditLogWriter(AuditLogRepository auditLogRepository,
                          UserAccountRepository userAccountRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void writeNewTransaction(Long actorUserId,
                                    String eventCode,
                                    String moduleCode,
                                    String resourceType,
                                    String resourceId,
                                    String result,
                                    String ipAddress,
                                    String changeSummary) {
        try {
            Long safeActorId = (actorUserId != null && userAccountRepository.existsById(actorUserId))
                    ? actorUserId
                    : null;

            AuditLog audit = new AuditLog();
            audit.setActorUserId(safeActorId);
            audit.setEventCode(eventCode);
            audit.setModuleCode(moduleCode);
            audit.setResourceType(resourceType);
            audit.setResourceId(resourceId);
            audit.setResult(result);
            audit.setIpAddress(ipAddress);
            audit.setChangeSummary(changeSummary != null && changeSummary.length() > 1000
                    ? changeSummary.substring(0, 1000)
                    : changeSummary);
            auditLogRepository.save(audit);
        } catch (Exception ex) {
            log.warn("寫入稽核日誌失敗 (event={}): {}", eventCode, ex.getMessage());
        }
    }
}
