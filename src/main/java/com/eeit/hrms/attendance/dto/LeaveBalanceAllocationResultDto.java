package com.eeit.hrms.attendance.dto;

public record LeaveBalanceAllocationResultDto(int employeeCount, int createdCount,
        int updatedCount, int allocatedMinutes) {}
