package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.InsuranceRate;
import com.eeit.hrms.payroll.repository.InsuranceRateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class InsuranceRateService {

    @Autowired
    private InsuranceRateRepository rateRepo;

    public List<InsuranceRate> getAllRates() {
        return rateRepo.findAll();
    }

    public InsuranceRate saveRate(InsuranceRate rate) {
        BigDecimal totalRatio = rate.getEmployeeRatio()
                .add(rate.getEmployerRatio())
                .add(rate.getGovernmentRatio());
        if (totalRatio.compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalArgumentException("攔截：員工、雇主與政府負擔比例加總必須等於 1.00（目前為 " + totalRatio + "）！");
        }
        return rateRepo.save(rate);
    }

    public void deleteRate(Long id) {
        rateRepo.deleteById(id);
    }
}
