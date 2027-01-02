package com.eeit.hrms.attendance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.eeit.hrms.attendance.entity.LeaveType;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {

    Optional<LeaveType> findByLeaveTypeCode(String leaveTypeCode);

    boolean existsByLeaveTypeCode(String leaveTypeCode);

    List<LeaveType> findByIsActiveTrueOrderByLeaveTypeIdAsc();
}
