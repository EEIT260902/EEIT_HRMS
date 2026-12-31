package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.EmployeeInsuranceSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EmployeeInsuranceSettingRepository extends JpaRepository<EmployeeInsuranceSetting, Long> {
    Optional<EmployeeInsuranceSetting> findByEmployeeId(Long employeeId);
}
