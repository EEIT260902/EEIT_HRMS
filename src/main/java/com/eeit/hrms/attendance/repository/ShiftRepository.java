package com.eeit.hrms.attendance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.eeit.hrms.attendance.entity.Shift;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    Optional<Shift> findByShiftCode(String shiftCode);

    boolean existsByShiftCode(String shiftCode);

    List<Shift> findByIsActiveTrueOrderByShiftCodeAsc();
}
