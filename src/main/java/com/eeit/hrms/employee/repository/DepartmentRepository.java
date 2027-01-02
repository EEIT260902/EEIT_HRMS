package com.eeit.hrms.employee.repository;

import com.eeit.hrms.employee.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    List<Department> findAllByOrderByDepartmentCodeAsc();

    List<Department> findByIsActiveTrueOrderByDepartmentCodeAsc();

    Optional<Department> findByDepartmentCodeIgnoreCase(String departmentCode);

    boolean existsByDepartmentCodeIgnoreCase(String departmentCode);

    boolean existsByDepartmentCodeIgnoreCaseAndDepartmentIdNot(String departmentCode, Long departmentId);

    long countByIsActiveTrue();
}
