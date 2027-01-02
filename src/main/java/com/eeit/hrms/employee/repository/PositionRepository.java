package com.eeit.hrms.employee.repository;

import com.eeit.hrms.employee.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PositionRepository extends JpaRepository<Position, Long> {

    List<Position> findAllByOrderByPositionCodeAsc();

    List<Position> findByIsActiveTrueOrderByPositionCodeAsc();

    Optional<Position> findByPositionCodeIgnoreCase(String positionCode);

    boolean existsByPositionCodeIgnoreCase(String positionCode);

    boolean existsByPositionCodeIgnoreCaseAndPositionIdNot(String positionCode, Long positionId);

    long countByIsActiveTrue();
}
