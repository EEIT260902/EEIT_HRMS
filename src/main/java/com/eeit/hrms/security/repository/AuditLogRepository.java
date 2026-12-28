package com.eeit.hrms.security.repository;

import com.eeit.hrms.security.entity.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop15ByOrderByCreatedAtDesc();

    long countByResultIn(Collection<String> results);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:result IS NULL OR :result = '' OR a.result = :result)
              AND (:moduleCode IS NULL OR :moduleCode = '' OR a.moduleCode = :moduleCode)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(a.eventCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.changeSummary, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(COALESCE(a.resourceId, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY a.createdAt DESC
            """)
    List<AuditLog> searchLogs(@Param("result") String result,
                              @Param("moduleCode") String moduleCode,
                              @Param("keyword") String keyword,
                              Pageable pageable);
}
