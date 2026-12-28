package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.PermissionChangeApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PermissionChangeApprovalRepository
        extends JpaRepository<PermissionChangeApproval, PermissionChangeApproval.Id> {

    List<PermissionChangeApproval> findById_RequestIdOrderByDecidedAtAsc(Long requestId);

    List<PermissionChangeApproval> findAllByOrderByDecidedAtAsc();
}
