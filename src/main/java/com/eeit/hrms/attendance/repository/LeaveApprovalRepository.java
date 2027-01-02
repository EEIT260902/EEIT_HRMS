package com.eeit.hrms.attendance.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.eeit.hrms.attendance.entity.LeaveApproval;

public interface LeaveApprovalRepository extends JpaRepository<LeaveApproval, Long> {

    @Query("""
        SELECT la FROM LeaveApproval la
        JOIN FETCH la.approver
        WHERE la.leaveRequest.leaveRequestId = :leaveRequestId
        ORDER BY la.decidedAt ASC
        """)
    List<LeaveApproval> findByLeaveRequestIdWithApprover(@Param("leaveRequestId") Long leaveRequestId);

    List<LeaveApproval> findByApprover_EmployeeIdOrderByDecidedAtDesc(Long approverId);
    
    List<LeaveApproval> findByLeaveRequest_LeaveRequestIdOrderByDecidedAtDesc(Long leaveRequestId);

}
