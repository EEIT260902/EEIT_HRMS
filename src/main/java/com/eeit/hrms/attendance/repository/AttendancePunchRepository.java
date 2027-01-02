package com.eeit.hrms.attendance.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.eeit.hrms.attendance.entity.AttendancePunch;

public interface AttendancePunchRepository extends JpaRepository<AttendancePunch, Long> {

    Optional<AttendancePunch> findBySourceEventKey(String sourceEventKey);

    boolean existsBySourceEventKey(String sourceEventKey);

    List<AttendancePunch> findByEmployee_EmployeeIdAndPunchedAtBetweenOrderByPunchedAtAsc(
            Long employeeId, LocalDateTime startUtc, LocalDateTime endUtc);

    List<AttendancePunch> findByAttendanceRecord_AttendanceIdOrderByPunchedAtAsc(Long attendanceId);
}
