package com.eeit.hrms.employee.service;

import com.eeit.hrms.employee.dto.OnboardingOfferCommand;

public interface EmployeeOnboardingService {

    Long createFromOffer(OnboardingOfferCommand command);
}
