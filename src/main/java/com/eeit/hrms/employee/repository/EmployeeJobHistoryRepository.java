package com.eeit.hrms.employee.repository;

import com.eeit.hrms.employee.entity.EmployeeJobHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface EmployeeJobHistoryRepository extends JpaRepository<EmployeeJobHistory, Long> {

    @Query("""
            SELECT h FROM EmployeeJobHistory h
            JOIN FETCH h.employee e
            LEFT JOIN FETCH h.oldDepartment
            LEFT JOIN FETCH h.newDepartment
            LEFT JOIN FETCH h.oldPosition
            LEFT JOIN FETCH h.newPosition
            LEFT JOIN FETCH h.oldManager
            LEFT JOIN FETCH h.newManager
            WHERE e.employeeId = :employeeId
            ORDER BY h.effectiveDate DESC, h.historyId DESC
            """)
    List<EmployeeJobHistory> findByEmployeeIdWithDetails(@Param("employeeId") Long employeeId);

    @Query("""
            SELECT h FROM EmployeeJobHistory h
            JOIN FETCH h.employee e
            LEFT JOIN FETCH h.oldDepartment
            LEFT JOIN FETCH h.newDepartment
            LEFT JOIN FETCH h.oldPosition
            LEFT JOIN FETCH h.newPosition
            LEFT JOIN FETCH h.oldManager
            LEFT JOIN FETCH h.newManager
            WHERE e.employeeId IN :employeeIds
            ORDER BY h.effectiveDate DESC, h.historyId DESC
            """)
    List<EmployeeJobHistory> findByEmployeeIdsWithDetails(@Param("employeeIds") Collection<Long> employeeIds);
}
