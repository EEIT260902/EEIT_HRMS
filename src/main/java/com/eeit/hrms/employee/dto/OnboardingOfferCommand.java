package com.eeit.hrms.employee.dto;

import java.time.LocalDate;

public record OnboardingOfferCommand(
        String employeeNo,
        String fullName,
        String gender,
        String email,
        String phone,
        Long departmentId,
        Long positionId,
        Long managerId,
        LocalDate hireDate,
        String cardUid,
        String employmentStatus,
        String username,
        String rawInitialPassword
) {
    public OnboardingOfferCommand(
            String employeeNo,
            String fullName,
            String email,
            String phone,
            Long departmentId,
            Long positionId,
            Long managerId,
            LocalDate hireDate,
            String cardUid,
            String employmentStatus,
            String username,
            String rawInitialPassword
    ) {
        this(employeeNo, fullName, null, email, phone, departmentId, positionId, managerId,
                hireDate, cardUid, employmentStatus, username, rawInitialPassword);
    }
}
