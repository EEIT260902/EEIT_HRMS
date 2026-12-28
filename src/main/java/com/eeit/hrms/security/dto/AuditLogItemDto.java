package com.eeit.hrms.security.dto;

import java.time.LocalDateTime;

public record AuditLogItemDto(
        Long auditId,
        Long actorUserId,
        String actorUsername,
        String actorDisplayName,
        String eventCode,
        String eventLabel,
        String moduleCode,
        String resourceType,
        String resourceId,
        String result,
        String ipAddress,
        String changeSummary,
        LocalDateTime createdAt
) {
}
