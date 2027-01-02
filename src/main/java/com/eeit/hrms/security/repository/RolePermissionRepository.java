package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.RolePermission;
import com.eeit.hrms.security.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    @Query("""
            SELECT rp FROM RolePermission rp
            JOIN FETCH rp.role r
            JOIN FETCH rp.permission p
            WHERE r.roleId IN :roleIds
              AND r.isActive = true
              AND p.isActive = true
            """)
    List<RolePermission> findActiveByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    @Query("""
            SELECT rp FROM RolePermission rp
            JOIN FETCH rp.role r
            JOIN FETCH rp.permission p
            WHERE r.roleId = :roleId
            """)
    List<RolePermission> findByRoleIdWithPermission(@Param("roleId") Long roleId);

    @Modifying
    @Query("DELETE FROM RolePermission rp WHERE rp.role.roleId = :roleId")
    void deleteByRoleId(@Param("roleId") Long roleId);
}
