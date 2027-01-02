package com.eeit.hrms.attendance.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.LeaveRequest;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    @Query("SELECT lr FROM LeaveRequest lr JOIN FETCH lr.leaveType WHERE lr.employee.employeeId = :employeeId ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByEmployeeWithType(@Param("employeeId") Long employeeId);

    @Query("""
        SELECT lr FROM LeaveRequest lr
        JOIN FETCH lr.employee e
        JOIN FETCH lr.leaveType lt
        WHERE e.manager.employeeId = :managerId AND lr.status = :status
        ORDER BY lr.startAt ASC
        """)
    List<LeaveRequest> findByManagerAndStatus(@Param("managerId") Long managerId, @Param("status") String status);

    List<LeaveRequest> findByStatusOrderByStartAtAsc(String status);
    boolean existsByLeaveType_LeaveTypeId(Long leaveTypeId);

    @Query("""
        SELECT COUNT(lr) > 0 FROM LeaveRequest lr
        WHERE lr.employee.employeeId = :employeeId AND lr.status IN :activeStatuses
          AND (:excludeId IS NULL OR lr.leaveRequestId <> :excludeId)
          AND lr.startAt < :endAt AND lr.endAt > :startAt
        """)
    boolean existsOverlappingLeave(@Param("employeeId") Long employeeId,
            @Param("startAt") LocalDateTime startAt, @Param("endAt") LocalDateTime endAt,
            @Param("activeStatuses") Collection<String> activeStatuses, @Param("excludeId") Long excludeId);

    @Query("""
        SELECT lr FROM LeaveRequest lr
        JOIN FETCH lr.employee e
        JOIN FETCH e.department
        JOIN FETCH lr.leaveType lt
        WHERE lr.status = 'APPROVED' AND lr.startAt < :periodEndUtc AND lr.endAt > :periodStartUtc
        ORDER BY e.department.departmentName, lt.leaveTypeName, lr.startAt
        """)
    List<LeaveRequest> findAllApprovedLeavesInPeriod(@Param("periodStartUtc") LocalDateTime periodStartUtc,
            @Param("periodEndUtc") LocalDateTime periodEndUtc);

    @Query("""
        SELECT COALESCE(SUM(lr.requestedMinutes), 0) FROM LeaveRequest lr
        WHERE lr.employee.employeeId = :employeeId AND lr.leaveType.leaveTypeId = :leaveTypeId
          AND lr.status = 'PENDING' AND lr.startAt >= :yearStartUtc AND lr.startAt < :yearEndUtc
        """)
    Long sumPendingMinutes(@Param("employeeId") Long employeeId, @Param("leaveTypeId") Long leaveTypeId,
            @Param("yearStartUtc") LocalDateTime yearStartUtc, @Param("yearEndUtc") LocalDateTime yearEndUtc);

    @Query("""
        SELECT lr FROM LeaveRequest lr
        JOIN FETCH lr.leaveType
        WHERE lr.employee.employeeId = :employeeId AND lr.status = 'APPROVED'
          AND lr.startAt < :periodEndUtc AND lr.endAt > :periodStartUtc
        ORDER BY lr.startAt ASC
        """)
    List<LeaveRequest> findApprovedLeavesInPeriod(@Param("employeeId") Long employeeId,
            @Param("periodStartUtc") LocalDateTime periodStartUtc, @Param("periodEndUtc") LocalDateTime periodEndUtc);
}
