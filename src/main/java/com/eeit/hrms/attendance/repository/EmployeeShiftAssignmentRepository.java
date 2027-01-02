package com.eeit.hrms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import com.eeit.hrms.employee.entity.Employee;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;

public interface EmployeeShiftAssignmentRepository extends JpaRepository<EmployeeShiftAssignment, Long> {

    /** Lock the employee row while attendance owns the assignment-write workflow. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Employee e WHERE e.employeeId = :employeeId")
    Optional<Employee> findEmployeeByIdForUpdate(@Param("employeeId") Long employeeId);

    List<EmployeeShiftAssignment> findByEmployee_EmployeeIdOrderByEffectiveFromDesc(Long employeeId);
    @Query("""
        SELECT a FROM EmployeeShiftAssignment a
        JOIN FETCH a.employee e
        JOIN FETCH e.department
        JOIN FETCH a.shift
        ORDER BY a.effectiveFrom DESC, e.employeeNo ASC
        """)
    List<EmployeeShiftAssignment> findAllWithDetails();



    @Query("""
        SELECT a FROM EmployeeShiftAssignment a
        JOIN FETCH a.shift
        WHERE a.employee.employeeId = :employeeId
          AND a.effectiveFrom <= :targetDate
          AND (a.effectiveTo IS NULL OR a.effectiveTo > :targetDate)
        """)
    Optional<EmployeeShiftAssignment> findEffectiveAssignment(
            @Param("employeeId") Long employeeId,
            @Param("targetDate") LocalDate targetDate);

    @Query("""
        SELECT COUNT(a) > 0 FROM EmployeeShiftAssignment a
        WHERE a.employee.employeeId = :employeeId
          AND (:excludeId IS NULL OR a.shiftAssignmentId <> :excludeId)
          AND (:newTo IS NULL OR a.effectiveFrom < :newTo)
          AND (a.effectiveTo IS NULL OR a.effectiveTo > :newFrom)
        """)
    boolean existsOverlappingAssignment(
            @Param("employeeId") Long employeeId,
            @Param("newFrom") LocalDate newFrom,
            @Param("newTo") LocalDate newTo,
            @Param("excludeId") Long excludeId);
}
