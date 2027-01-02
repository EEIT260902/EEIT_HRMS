package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Query("""
            SELECT u FROM UserAccount u
            LEFT JOIN FETCH u.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.position
            WHERE LOWER(u.username) = LOWER(:username)
            """)
    Optional<UserAccount> findByUsernameWithEmployee(@Param("username") String username);

    @Query("""
            SELECT u FROM UserAccount u
            LEFT JOIN FETCH u.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.position
            ORDER BY u.userId ASC
            """)
    List<UserAccount> findAllWithEmployee();

    @Query("""
            SELECT u FROM UserAccount u
            LEFT JOIN FETCH u.employee e
            WHERE u.userId = :userId
            """)
    Optional<UserAccount> findByIdWithEmployee(@Param("userId") Long userId);

    Optional<UserAccount> findByEmployee_EmployeeId(Long employeeId);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmployee_EmployeeId(Long employeeId);

    long countByIsActiveTrue();

    long countByAccountLockedTrue();

    @Query("""
            SELECT u.isActive, u.accountLocked, u.securityVersion
            FROM UserAccount u
            WHERE u.userId = :userId
            """)
    List<Object[]> findSecuritySnapshotById(@Param("userId") Long userId);

    @Modifying
    @Query("""
            UPDATE UserAccount u
            SET u.securityVersion = u.securityVersion + 1
            WHERE u.userId IN (
                SELECT ur.user.userId FROM UserRole ur WHERE ur.role.roleId = :roleId
            )
            """)
    int incrementSecurityVersionByRoleId(@Param("roleId") Long roleId);
}
