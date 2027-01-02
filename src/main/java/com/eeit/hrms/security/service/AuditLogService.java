package com.eeit.hrms.security.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AuditLogService {

    private final AuditLogWriter auditLogWriter;

    public AuditLogService(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    public void record(Long actorUserId,
                       String eventCode,
                       String moduleCode,
                       String resourceType,
                       String resourceId,
                       String result,
                       String ipAddress,
                       String changeSummary) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    String effectiveResult = (status == STATUS_ROLLED_BACK && "SUCCESS".equals(result))
                            ? "FAILURE"
                            : result;
                    auditLogWriter.writeNewTransaction(
                            actorUserId, eventCode, moduleCode, resourceType,
                            resourceId, effectiveResult, ipAddress, changeSummary
                    );
                }
            });
        } else {
            auditLogWriter.writeNewTransaction(
                    actorUserId, eventCode, moduleCode, resourceType,
                    resourceId, result, ipAddress, changeSummary
            );
        }
    }
}
