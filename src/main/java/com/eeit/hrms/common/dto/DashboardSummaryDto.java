package com.eeit.hrms.common.dto;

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
