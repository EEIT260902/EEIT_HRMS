package com.eeit.hrms.employee.repository;

import com.eeit.hrms.employee.entity.ResignationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ResignationRequestRepository extends JpaRepository<ResignationRequest, Long> {

    @Query("""
            SELECT r FROM ResignationRequest r
            JOIN FETCH r.employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            ORDER BY r.createdAt DESC
            """)
    List<ResignationRequest> findAllWithEmployeeDetails();

    @Query("""
            SELECT r FROM ResignationRequest r
            JOIN FETCH r.employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.employeeId = :employeeId
            ORDER BY r.createdAt DESC
            """)
    List<ResignationRequest> findByEmployeeIdWithDetails(@Param("employeeId") Long employeeId);

    @Query("""
            SELECT r FROM ResignationRequest r
            JOIN FETCH r.employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE e.manager.employeeId = :managerId OR e.employeeId = :managerId
            ORDER BY r.createdAt DESC
            """)
    List<ResignationRequest> findByManagerOrSelfWithDetails(@Param("managerId") Long managerId);

    @Query("""
            SELECT r FROM ResignationRequest r
            JOIN FETCH r.employee e
            JOIN FETCH e.department
            JOIN FETCH e.position
            LEFT JOIN FETCH e.manager
            WHERE r.requestId = :requestId
            """)
    Optional<ResignationRequest> findByIdWithDetails(@Param("requestId") Long requestId);

    boolean existsByEmployee_EmployeeIdAndStatusIn(Long employeeId, Collection<String> statuses);

    long countByStatus(String status);

    long countByEmployee_Manager_EmployeeIdAndStatus(Long managerId, String status);

    @Query("""
            SELECT COUNT(r) FROM ResignationRequest r
            JOIN r.employee e
            LEFT JOIN e.manager m
            WHERE r.status = :status
              AND e.employeeId <> :managerId
              AND (
                  m.employeeId = :managerId
                  OR (:departmentId IS NOT NULL AND e.department.departmentId = :departmentId)
              )
            """)
    long countByAssignedScopeAndStatus(@Param("managerId") Long managerId,
                                       @Param("departmentId") Long departmentId,
                                       @Param("status") String status);

}
