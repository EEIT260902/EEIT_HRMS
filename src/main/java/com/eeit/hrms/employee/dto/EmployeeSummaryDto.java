package com.eeit.hrms.employee.dto;

import java.time.LocalDate;

public record EmployeeSummaryDto(
        Long employeeId,
        String employeeNo,
        String fullName,
        String gender,
        String genderLabel,
        String email,
        String phone,
        Long departmentId,
        String departmentCode,
        String departmentName,
        Long positionId,
        String positionCode,
        String positionName,
        Long managerId,
        String managerName,
        LocalDate hireDate,
        LocalDate terminationDate,
        String cardUid,
        String employmentStatus,
        String employmentStatusLabel,
        String employmentStatusBadge,
        String avatarUrl,
        String emergencyContactName,
        String emergencyContactRelation,
        String emergencyContactPhone
) {
    public boolean isMale() {
        return "MALE".equalsIgnoreCase(gender);
    }

    public boolean isFemale() {
        return "FEMALE".equalsIgnoreCase(gender);
    }
}
