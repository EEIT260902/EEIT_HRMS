package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.EmployeeSalaryStructureItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeSalaryStructureItemRepository extends JpaRepository<EmployeeSalaryStructureItem, Long> {
    // 檢查此薪資項目是否已被員工核薪明細引用
    boolean existsByComponentId(Long componentId);
}
