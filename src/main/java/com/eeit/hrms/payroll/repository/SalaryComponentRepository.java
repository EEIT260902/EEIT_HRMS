package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.SalaryComponent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SalaryComponentRepository extends JpaRepository<SalaryComponent, Long> {
    List<SalaryComponent> findByIsActiveTrue();
}
