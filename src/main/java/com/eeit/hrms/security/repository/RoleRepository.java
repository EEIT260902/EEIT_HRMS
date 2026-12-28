package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    List<Role> findAllByOrderByRoleIdAsc();

    List<Role> findByIsActiveTrueOrderByRoleIdAsc();

    Optional<Role> findByRoleCodeIgnoreCase(String roleCode);

    boolean existsByRoleCodeIgnoreCase(String roleCode);
}
