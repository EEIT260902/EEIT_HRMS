package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.EmployeeSalaryStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmployeeSalaryStructureRepository extends JpaRepository<EmployeeSalaryStructure, Long> {
    List<EmployeeSalaryStructure> findByEmployeeIdAndStatus(Long employeeId, String status);
    List<EmployeeSalaryStructure> findByEmployeeIdOrderByVersionDesc(Long employeeId);
}
