package com.eeit.hrms.security.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 安全與越權稽核日誌服務：
 * - 若外層已有進行中交易，註冊於 afterCompletion 後再啟動 REQUIRES_NEW 獨立交易寫入，
 *   既保證外層交易回滾時仍能留存稽核紀錄，又避免 SQL Server FK_audit_actor 鎖等待自我死結。
 * - 若無外層交易（如 403 攔截器、登入失敗處理器），立即以 REQUIRES_NEW 寫入。
 */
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
