package com.eeit.hrms.employee.service;

import com.eeit.hrms.employee.dto.OnboardingOfferCommand;

/**
 * 模組 A 對外提供之報到轉正入職契約（供模組 D 招募確認報到時呼叫）。
 */
public interface EmployeeOnboardingService {

    /**
     * 於單一交易內建立 employees、初始 HIRE 異動歷程與 user_accounts（含預設 EMPLOYEE 角色），並回傳新建之 employeeId。
     */
    Long createFromOffer(OnboardingOfferCommand command);
}
