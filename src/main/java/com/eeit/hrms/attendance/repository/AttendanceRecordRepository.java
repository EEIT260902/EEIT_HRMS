package com.eeit.hrms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.AttendanceRecord;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByEmployee_EmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    @Query("""
        SELECT r FROM AttendanceRecord r
        LEFT JOIN FETCH r.shift
        WHERE r.employee.employeeId = :employeeId
          AND r.workDate BETWEEN :startDate AND :endDate
        ORDER BY r.workDate DESC
        """)
    List<AttendanceRecord> findByEmployeeAndDateRange(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    List<AttendanceRecord> findByWorkDateBetweenOrderByWorkDateAscEmployee_EmployeeIdAsc(
            LocalDate startDate, LocalDate endDate);

    boolean existsByShift_ShiftId(Long shiftId);
}
