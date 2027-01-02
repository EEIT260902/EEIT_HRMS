package com.eeit.hrms.employee.repository;

import com.eeit.hrms.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            ORDER BY e.employeeNo ASC
            """)
    List<Employee> findAllWithDetails();

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.employeeId = :employeeId
            """)
    Optional<Employee> findByIdWithDetails(@Param("employeeId") Long employeeId);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.cardUid = :cardUid
              AND e.employmentStatus IN :eligibleStatuses
            """)
    Optional<Employee> findByCardUidAndStatusIn(@Param("cardUid") String cardUid,
                                                @Param("eligibleStatuses") Collection<String> eligibleStatuses);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.manager.employeeId = :managerId
              AND e.employmentStatus NOT IN ('TERMINATED', 'RETIRED')
            ORDER BY e.employeeNo ASC
            """)
    List<Employee> findActiveDirectReports(@Param("managerId") Long managerId);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.department.departmentId = :departmentId
              AND e.employmentStatus NOT IN ('TERMINATED', 'RETIRED')
            ORDER BY e.employeeNo ASC
            """)
    List<Employee> findActiveByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("""
            SELECT e FROM Employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.employmentStatus NOT IN ('TERMINATED', 'RETIRED')
            ORDER BY e.employeeNo ASC
            """)
    List<Employee> findAllActiveWithDetails();

    boolean existsByEmployeeNoIgnoreCase(String employeeNo);

    boolean existsByEmployeeNoIgnoreCaseAndEmployeeIdNot(String employeeNo, Long employeeId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndEmployeeIdNot(String email, Long employeeId);

    boolean existsByCardUidIgnoreCase(String cardUid);

    boolean existsByCardUidIgnoreCaseAndEmployeeIdNot(String cardUid, Long employeeId);

    long countByDepartment_DepartmentIdAndEmploymentStatusNotIn(Long departmentId, Collection<String> excludedStatuses);

    long countByPosition_PositionIdAndEmploymentStatusNotIn(Long positionId, Collection<String> excludedStatuses);

    long countByEmploymentStatusNotIn(Collection<String> excludedStatuses);

    long countByManager_EmployeeIdAndEmploymentStatusNotIn(Long managerId, Collection<String> excludedStatuses);
}
