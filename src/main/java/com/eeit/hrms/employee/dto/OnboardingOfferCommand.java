package com.eeit.hrms.employee.dto;

import java.time.LocalDate;

/**
 * 跨模組（供模組 D 招募確認報到呼叫 EmployeeOnboardingService.createFromOffer）入職建檔參數。
 */
public record OnboardingOfferCommand(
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
}
