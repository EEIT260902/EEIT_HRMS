package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.UserPermissionGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserPermissionGrantRepository extends JpaRepository<UserPermissionGrant, Long> {

    @Query("""
            SELECT g FROM UserPermissionGrant g
            JOIN FETCH g.permission p
            WHERE g.user.userId = :userId
              AND g.revokedAt IS NULL
              AND g.validFrom <= :now
              AND g.validUntil > :now
              AND p.isActive = true
            ORDER BY p.moduleCode ASC, p.permissionId ASC
            """)
    List<UserPermissionGrant> findEffectiveGrants(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Query("""
            SELECT g FROM UserPermissionGrant g
            JOIN FETCH g.permission p
            WHERE g.user.userId = :userId
              AND g.revokedAt IS NULL
              AND g.validUntil > :now
              AND p.isActive = true
            ORDER BY g.createdAt DESC
            """)
    List<UserPermissionGrant> findActiveGrantsByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Query("""
            SELECT g.user.userId, COUNT(g)
            FROM UserPermissionGrant g
            WHERE g.revokedAt IS NULL
              AND g.validUntil > :now
            GROUP BY g.user.userId
            """)
    List<Object[]> countActiveGrantsGroupedByUser(@Param("now") LocalDateTime now);

    @Query("""
            SELECT g FROM UserPermissionGrant g
            WHERE g.grantId = :grantId
              AND g.user.userId = :userId
            """)
    Optional<UserPermissionGrant> findByGrantIdAndUserId(@Param("grantId") Long grantId, @Param("userId") Long userId);
}
