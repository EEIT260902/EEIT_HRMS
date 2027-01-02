package com.eeit.hrms.attendance.dto;

public record LeaveBalanceManagementDto(Long leaveBalanceId, Long employeeId, String employeeNo,
        String employeeName, String departmentName, String positionName, Long leaveTypeId,
        String leaveTypeCode, String leaveTypeName, Short balanceYear, Integer allocatedMinutes,
        Integer usedMinutes, Integer remainingMinutes) {}
