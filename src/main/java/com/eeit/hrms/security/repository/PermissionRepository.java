package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderByModuleCodeAscPermissionIdAsc();

    List<Permission> findByIsActiveTrueOrderByModuleCodeAscPermissionIdAsc();

    Optional<Permission> findByPermissionCodeIgnoreCase(String permissionCode);
}
