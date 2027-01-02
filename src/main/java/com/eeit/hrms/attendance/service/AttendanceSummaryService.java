package com.eeit.hrms.attendance.service;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.eeit.hrms.attendance.entity.AttendanceSummary;
import com.eeit.hrms.attendance.repository.AttendanceSummaryItemRepository;
import com.eeit.hrms.attendance.repository.AttendanceSummaryRepository;
import com.eeit.hrms.common.exception.BusinessException;

/** B -> C read-only contract. Only finalized/current snapshots are exposed. */
@Service
public class AttendanceSummaryService {
    private final AttendanceSummaryRepository summaries;
    private final AttendanceSummaryItemRepository items;
    public AttendanceSummaryService(AttendanceSummaryRepository summaries,AttendanceSummaryItemRepository items){this.summaries=summaries;this.items=items;}

    @Transactional(readOnly=true)
    public Optional<Map<String,Object>> getCurrentSummary(Long employeeId,YearMonth period){
        if(employeeId==null||period==null)throw new BusinessException("employeeId 與 YearMonth 為必要參數");
        return summaries.findByEmployee_EmployeeIdAndPeriodStartAndIsCurrentTrue(employeeId,period.atDay(1))
            .filter(s->"FINALIZED".equals(s.getStatus())).map(this::toContract);
    }
    @Transactional(readOnly=true)
    public Map<String,Object> requireCurrentSummary(Long employeeId,YearMonth period){
        return getCurrentSummary(employeeId,period).orElseThrow(()->new BusinessException("找不到該員工月份的已確認考勤月結版本"));
    }
    private Map<String,Object> toContract(AttendanceSummary s){
        Map<String,Object> out=new LinkedHashMap<>();out.put("employeeId",s.getEmployee().getEmployeeId());out.put("yearMonth",YearMonth.from(s.getPeriodStart()).toString());out.put("summaryId",s.getSummaryId());out.put("revisionNo",s.getRevisionNo());
        out.put("items",items.findBySummary_SummaryIdOrderBySummaryItemIdAsc(s.getSummaryId()).stream().map(i->{Map<String,Object> item=new LinkedHashMap<>();item.put("itemCode",i.getItemCode());item.put("minutes",i.getMinutes());item.put("paidRatioSnapshot",i.getPaidRatioSnapshot());return item;}).toList());return out;
    }
}
