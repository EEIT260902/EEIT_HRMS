package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.InsuranceRate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InsuranceRateRepository extends JpaRepository<InsuranceRate, Long> {
    Optional<InsuranceRate> findFirstByInsuranceTypeOrderByEffectiveFromDesc(String insuranceType);
}
