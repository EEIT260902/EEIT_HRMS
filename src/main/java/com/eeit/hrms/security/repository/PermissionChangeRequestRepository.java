package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.PermissionChangeRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionChangeRequestRepository extends JpaRepository<PermissionChangeRequest, Long> {

    List<PermissionChangeRequest> findAllByOrderByCreatedAtDesc();

    List<PermissionChangeRequest> findByStatusInOrderByCreatedAtDesc(Collection<String> statuses);

    long countByStatusIn(Collection<String> statuses);
}
