package com.eeit.hrms.common.dto;

/**
 * 首頁儀表板待辦與概況卡片 DTO。
 */
public record DashboardSummaryDto(
        String employeeNo,
        String departmentName,
        String positionName,
        long activeEmployeeCount,
        long activeDepartmentCount,
        long activePositionCount,
        long pendingResignationCount,
        long approvedResignationCount,
        long directReportCount,
        long activeUserAccountCount
) {
}
