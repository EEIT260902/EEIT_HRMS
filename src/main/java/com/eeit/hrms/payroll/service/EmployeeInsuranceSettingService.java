package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.EmployeeInsuranceSetting;
import com.eeit.hrms.payroll.repository.EmployeeInsuranceSettingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class EmployeeInsuranceSettingService {

    @Autowired
    private EmployeeInsuranceSettingRepository settingRepo;

    public List<EmployeeInsuranceSetting> getAllSettings() {
        return settingRepo.findAll();
    }

    public EmployeeInsuranceSetting saveSetting(EmployeeInsuranceSetting input) {
        if (input.getDependentsCount() < 0 || input.getDependentsCount() > 3) {
            throw new IllegalArgumentException("眷屬口數必須介於 0 至 3 口之間！");
        }
        if (input.getVoluntaryPensionRate().compareTo(BigDecimal.ZERO) < 0 ||
            input.getVoluntaryPensionRate().compareTo(new BigDecimal("6.00")) > 0) {
            throw new IllegalArgumentException("勞退自提比例必須介於 0% 至 6% 之間！");
        }

        EmployeeInsuranceSetting entity = settingRepo.findByEmployeeId(input.getEmployeeId())
                .orElse(new EmployeeInsuranceSetting());
        entity.setEmployeeId(input.getEmployeeId());
        entity.setDependentsCount(input.getDependentsCount());
        entity.setVoluntaryPensionRate(input.getVoluntaryPensionRate());
        if (input.getInsuredSalary() != null) {
            entity.setInsuredSalary(input.getInsuredSalary());
        }
        return settingRepo.save(entity);
    }
}
