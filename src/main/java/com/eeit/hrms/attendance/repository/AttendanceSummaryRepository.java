package com.eeit.hrms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.AttendanceSummary;

public interface AttendanceSummaryRepository extends JpaRepository<AttendanceSummary, Long> {

    Optional<AttendanceSummary> findByEmployee_EmployeeIdAndPeriodStartAndIsCurrentTrue(
            Long employeeId, LocalDate periodStart);

    List<AttendanceSummary> findByEmployee_EmployeeIdAndPeriodStartOrderByRevisionNoDesc(
            Long employeeId, LocalDate periodStart);

    @Query("""
        SELECT COALESCE(MAX(s.revisionNo), 0) FROM AttendanceSummary s
        WHERE s.employee.employeeId = :employeeId
          AND s.periodStart = :periodStart
        """)
    Integer findMaxRevisionNo(
            @Param("employeeId") Long employeeId,
            @Param("periodStart") LocalDate periodStart);

    List<AttendanceSummary> findByPeriodStartAndStatusOrderByEmployee_EmployeeIdAsc(
            LocalDate periodStart, String status);

    List<AttendanceSummary> findByPeriodStartAndIsCurrentTrueOrderByEmployee_EmployeeIdAsc(
            LocalDate periodStart);
}
