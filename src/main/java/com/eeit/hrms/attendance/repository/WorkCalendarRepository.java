package com.eeit.hrms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.eeit.hrms.attendance.entity.WorkCalendar;

public interface WorkCalendarRepository extends JpaRepository<WorkCalendar, LocalDate> {
	
    List<WorkCalendar> findByWorkDateBetween(LocalDate startDate, LocalDate endDate);

}
