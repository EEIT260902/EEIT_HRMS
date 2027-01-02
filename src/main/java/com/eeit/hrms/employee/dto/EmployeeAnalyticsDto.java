package com.eeit.hrms.employee.dto;

import java.util.List;
import java.util.Map;

public record EmployeeAnalyticsDto(
        long totalVisibleCount,
        long workingRosterCount,
        long regularCount,
        long probationCount,
        long flexibleCount,
        long otherRosterCount,
        long separatedCount,
        int regularPct,
        int probationPct,
        int flexiblePct,
        int otherPct,
        long cardBoundCount,
        int cardCoveragePct,
        long monthlyChangeCount,
        long monthlyHireCount,
        long monthlyTransferCount,
        long monthlySeparationCount,
        long totalHistoryCount,
        List<DeptBarItem> departmentBars,
        Map<Long, Long> directReportCountByEmpId
) {
    public EmployeeAnalyticsDto(
            long totalVisibleCount,
            long workingRosterCount,
            long regularCount,
            long probationCount,
            long flexibleCount,
            long otherRosterCount,
            long separatedCount,
            int regularPct,
            int probationPct,
            int flexiblePct,
            int otherPct,
            long cardBoundCount,
            int cardCoveragePct,
            List<DeptBarItem> departmentBars,
            Map<Long, Long> directReportCountByEmpId) {
        this(totalVisibleCount, workingRosterCount, regularCount, probationCount,
                flexibleCount, otherRosterCount, separatedCount,
                regularPct, probationPct, flexiblePct, otherPct,
                cardBoundCount, cardCoveragePct,
                0L, 0L, 0L, 0L, 0L,
                departmentBars, directReportCountByEmpId);
    }

    public record DeptBarItem(
            String departmentCode,
            String departmentName,
            long count,
            int percentage
    ) {
    }
}
