package com.eeit.hrms.attendance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.LeaveBalance;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    Optional<LeaveBalance> findByEmployee_EmployeeIdAndLeaveType_LeaveTypeIdAndBalanceYear(
            Long employeeId, Long leaveTypeId, Short balanceYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employee.employeeId = :employeeId AND lb.leaveType.leaveTypeId = :leaveTypeId AND lb.balanceYear = :year")
    Optional<LeaveBalance> findForUpdate(@Param("employeeId") Long employeeId,
            @Param("leaveTypeId") Long leaveTypeId, @Param("year") Short year);

    @Query("""
        SELECT lb FROM LeaveBalance lb
        JOIN FETCH lb.leaveType
        WHERE lb.employee.employeeId = :employeeId
          AND lb.balanceYear = :year
        ORDER BY lb.leaveType.leaveTypeId ASC
        """)
    List<LeaveBalance> findByEmployeeAndYear(
            @Param("employeeId") Long employeeId,
            @Param("year") Short year);

    @Query("""
        SELECT lb FROM LeaveBalance lb
        JOIN FETCH lb.employee e
        JOIN FETCH e.department
        JOIN FETCH e.position
        JOIN FETCH lb.leaveType lt
        WHERE lt.leaveTypeId = :leaveTypeId AND lb.balanceYear = :year
        ORDER BY e.employeeNo ASC
        """)
    List<LeaveBalance> findManagementRows(@Param("leaveTypeId") Long leaveTypeId,
            @Param("year") Short year);

    List<LeaveBalance> findByLeaveType_LeaveTypeIdAndBalanceYear(Long leaveTypeId, Short balanceYear);

    boolean existsByLeaveType_LeaveTypeId(Long leaveTypeId);
}
