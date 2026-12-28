package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.UserRole;
import com.eeit.hrms.security.entity.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {

    @Query("""
            SELECT ur FROM UserRole ur
            JOIN FETCH ur.role r
            WHERE ur.user.userId = :userId
              AND r.isActive = true
            ORDER BY r.roleId ASC
            """)
    List<UserRole> findActiveRolesByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT ur FROM UserRole ur
            JOIN FETCH ur.role r
            JOIN FETCH ur.user u
            ORDER BY u.userId ASC, r.roleId ASC
            """)
    List<UserRole> findAllWithUserAndRole();

    @Modifying
    @Query("DELETE FROM UserRole ur WHERE ur.user.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
