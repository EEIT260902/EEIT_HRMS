package com.eeit.hrms.employee.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record JobHistoryDto(
        Long historyId,
        Long employeeId,
        String employeeNo,
        String employeeName,
        String changeType,
        LocalDate effectiveDate,
        String oldDepartmentName,
        String newDepartmentName,
        String oldPositionName,
        String newPositionName,
        String oldManagerName,
        String newManagerName,
        String reason,
        Long changedBy,
        LocalDateTime createdAt
) {
}
