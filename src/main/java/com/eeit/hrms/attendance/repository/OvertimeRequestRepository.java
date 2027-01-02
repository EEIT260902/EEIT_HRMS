package com.eeit.hrms.attendance.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.OvertimeRequest;

public interface OvertimeRequestRepository extends JpaRepository<OvertimeRequest, Long> {

    List<OvertimeRequest> findByEmployee_EmployeeIdOrderByStartAtDesc(Long employeeId);

    @Query("""
        SELECT ot FROM OvertimeRequest ot
        JOIN FETCH ot.employee e
        WHERE e.manager.employeeId = :managerId
          AND ot.status = :status
        ORDER BY ot.startAt ASC
        """)
    List<OvertimeRequest> findByManagerAndStatus(
            @Param("managerId") Long managerId,
            @Param("status") String status);

    List<OvertimeRequest> findByStatusOrderByStartAtAsc(String status);

    @Query("""
        SELECT COUNT(ot) > 0 FROM OvertimeRequest ot
        WHERE ot.employee.employeeId = :employeeId
          AND ot.status IN :activeStatuses
          AND (:excludeId IS NULL OR ot.overtimeRequestId <> :excludeId)
          AND ot.startAt < :endAt
          AND ot.endAt > :startAt
        """)
    boolean existsOverlappingOvertime(
            @Param("employeeId") Long employeeId,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt,
            @Param("activeStatuses") Collection<String> activeStatuses,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT COALESCE(SUM(ot.approvedMinutes), 0) FROM OvertimeRequest ot
        WHERE ot.employee.employeeId = :employeeId
          AND ot.status = 'APPROVED'
          AND ot.startAt >= :monthStartUtc
          AND ot.startAt < :monthEndUtc
        """)
    Long sumApprovedMinutesInMonth(
            @Param("employeeId") Long employeeId,
            @Param("monthStartUtc") LocalDateTime monthStartUtc,
            @Param("monthEndUtc") LocalDateTime monthEndUtc);

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN ot.status = 'APPROVED' THEN COALESCE(ot.approvedMinutes, 0) ELSE ot.requestedMinutes END), 0) FROM OvertimeRequest ot
        WHERE ot.employee.employeeId = :employeeId
          AND ot.status IN ('PENDING', 'APPROVED')
          AND ot.startAt >= :monthStartUtc
          AND ot.startAt < :monthEndUtc
        """)
    Long sumCommittedMinutesInMonth(
            @Param("employeeId") Long employeeId,
            @Param("monthStartUtc") LocalDateTime monthStartUtc,
            @Param("monthEndUtc") LocalDateTime monthEndUtc);

    @Query("""
        SELECT COUNT(ot) FROM OvertimeRequest ot
        WHERE ot.employee.employeeId = :employeeId
          AND ot.status = 'PENDING'
          AND ot.startAt < :periodEndUtc AND ot.endAt > :periodStartUtc
        """)
    long countPendingInPeriod(@Param("employeeId") Long employeeId,
            @Param("periodStartUtc") LocalDateTime periodStartUtc,
            @Param("periodEndUtc") LocalDateTime periodEndUtc);

    @Query("""
        SELECT ot FROM OvertimeRequest ot
        WHERE ot.employee.employeeId = :employeeId
          AND ot.status = 'APPROVED'
          AND ot.startAt >= :periodStartUtc
          AND ot.startAt < :periodEndUtc
        ORDER BY ot.startAt ASC
        """)
    List<OvertimeRequest> findApprovedOvertimesInPeriod(
            @Param("employeeId") Long employeeId,
            @Param("periodStartUtc") LocalDateTime periodStartUtc,
            @Param("periodEndUtc") LocalDateTime periodEndUtc);
}
