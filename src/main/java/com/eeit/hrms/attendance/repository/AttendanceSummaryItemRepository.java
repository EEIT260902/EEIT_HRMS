package com.eeit.hrms.attendance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.eeit.hrms.attendance.entity.AttendanceSummaryItem;

public interface AttendanceSummaryItemRepository extends JpaRepository<AttendanceSummaryItem, Long> {

    List<AttendanceSummaryItem> findBySummary_SummaryIdOrderBySummaryItemIdAsc(Long summaryId);

    Optional<AttendanceSummaryItem> findBySummary_SummaryIdAndItemCode(Long summaryId, String itemCode);
}
