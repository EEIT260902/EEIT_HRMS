package com.eeit.hrms.attendance.dto;
import java.time.LocalDate;
public record ShiftAssignmentDto(Long shiftAssignmentId, Long employeeId, String employeeNo,
        String employeeName, String departmentName, Long shiftId, String shiftCode,
        String shiftName, LocalDate effectiveFrom, LocalDate effectiveTo) {}
