package com.eeit.hrms.attendance.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.eeit.hrms.attendance.entity.*;
import com.eeit.hrms.attendance.repository.*;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.repository.UserAccountRepository;

@Service
public class AttendanceReportingService {
    private final EmployeeRepository employees; private final AttendanceRecordRepository records;
    private final LeaveRequestRepository leaves; private final OvertimeRequestRepository overtimes;
    private final EmployeeShiftAssignmentRepository assignments; private final WorkCalendarRepository calendars;
    private final AttendanceSummaryRepository summaries; private final AttendanceSummaryItemRepository items;
    private final UserAccountRepository users; private final LeaveService leaveService;
    public AttendanceReportingService(EmployeeRepository employees, AttendanceRecordRepository records,
            LeaveRequestRepository leaves, OvertimeRequestRepository overtimes,
            EmployeeShiftAssignmentRepository assignments, WorkCalendarRepository calendars,
            AttendanceSummaryRepository summaries, AttendanceSummaryItemRepository items, UserAccountRepository users,
            LeaveService leaveService) {
        this.employees=employees;this.records=records;this.leaves=leaves;this.overtimes=overtimes;
        this.assignments=assignments;this.calendars=calendars;this.summaries=summaries;this.items=items;this.users=users;this.leaveService=leaveService;
    }

    @Transactional(readOnly=true)
    public List<Map<String,Object>> leaveStatistics(YearMonth ym) {
        LocalDateTime start=utc(ym.atDay(1).atStartOfDay()), end=utc(ym.plusMonths(1).atDay(1).atStartOfDay());
        Map<String,Map<String,Object>> grouped=new TreeMap<>();
        for (LeaveRequest r: leaves.findAllApprovedLeavesInPeriod(start,end)) {
            LocalDateTime overlapStart=r.getStartAt().isAfter(start)?r.getStartAt():start;
            LocalDateTime overlapEnd=r.getEndAt().isBefore(end)?r.getEndAt():end;
            int mins=leaveService.calculateLeaveMinutes(r.getEmployee().getEmployeeId(),toTaipei(overlapStart),toTaipei(overlapEnd)).getCalculatedMinutes();
            String dept=r.getEmployee().getDepartment()==null?"未分類":r.getEmployee().getDepartment().getDepartmentName();
            String key=dept+"|"+r.getLeaveType().getLeaveTypeCode();
            Map<String,Object> row=grouped.computeIfAbsent(key,k->{Map<String,Object> m=new LinkedHashMap<>();m.put("departmentName",dept);m.put("leaveTypeCode",r.getLeaveType().getLeaveTypeCode());m.put("leaveTypeName",r.getLeaveType().getLeaveTypeName());m.put("requestCount",0L);m.put("totalMinutes",0L);return m;});
            row.put("requestCount",(Long)row.get("requestCount")+1);row.put("totalMinutes",(Long)row.get("totalMinutes")+mins);
        }
        return new ArrayList<>(grouped.values());
    }

    @Transactional
    public Map<String,Object> settle(YearMonth ym, Long userId) {
        if (ym==null || !ym.isBefore(YearMonth.now(LeaveService.TAIPEI_ZONE))) throw new BusinessException("僅可結算已結束的月份（上個月或更早）");
        LocalDate first=ym.atDay(1), next=ym.plusMonths(1).atDay(1);
        LocalDateTime startUtc=utc(first.atStartOfDay()), endUtc=utc(next.atStartOfDay());
        if (!leaves.findByStatusOrderByStartAtAsc("PENDING").stream().noneMatch(r->r.getStartAt().isBefore(endUtc)&&r.getEndAt().isAfter(startUtc)))
            throw new BusinessException("該月份仍有待審請假單，請先完成簽核再月結");
        if (!overtimes.findByStatusOrderByStartAtAsc("PENDING").stream().noneMatch(r->r.getStartAt().isBefore(endUtc)&&r.getEndAt().isAfter(startUtc)))
            throw new BusinessException("該月份仍有待審加班單，請先完成簽核再月結");
        List<AttendanceRecord> monthRecords=records.findByWorkDateBetweenOrderByWorkDateAscEmployee_EmployeeIdAsc(first,ym.atEndOfMonth());
        if (monthRecords.stream().anyMatch(r->r.getClockInAt()!=null&&r.getClockOutAt()==null))
            throw new BusinessException("該月份存在未完成下班打卡的出勤紀錄，請先處理異常再月結");
        UserAccount operator=users.findById(userId).orElseThrow(()->new BusinessException("找不到目前登入帳號"));
        List<Employee> active=employees.findAllWithDetails().stream()
                .filter(e -> e.getHireDate()!=null && !e.getHireDate().isAfter(ym.atEndOfMonth()))
                .filter(e -> e.getTerminationDate()==null || !e.getTerminationDate().isBefore(first))
                .toList();
        int created=0, skipped=0;
        for(Employee e:active){
            assignments.findEmployeeByIdForUpdate(e.getEmployeeId())
                    .orElseThrow(()->new BusinessException("月結時找不到員工資料："+e.getEmployeeId()));
            Optional<AttendanceSummary> current=summaries.findByEmployee_EmployeeIdAndPeriodStartAndIsCurrentTrue(e.getEmployeeId(),first);
            if(current.isPresent()){skipped++;continue;}
            int revision=summaries.findMaxRevisionNo(e.getEmployeeId(),first)+1;
            AttendanceSummary s=new AttendanceSummary();s.setEmployee(e);s.setPeriodStart(first);s.setRevisionNo(revision);s.setStatus("FINALIZED");s.setIsCurrent(true);
            s.setFinalizedAt(LocalDateTime.now(ZoneOffset.UTC));s.setFinalizedBy(operator);AttendanceSummary savedSummary=summaries.save(s);
            List<AttendanceRecord> empRecords=monthRecords.stream().filter(r->r.getEmployee().getEmployeeId().equals(e.getEmployeeId())).toList();
            int worked=empRecords.stream().map(AttendanceRecord::getWorkedMinutes).filter(Objects::nonNull).mapToInt(Integer::intValue).sum();
            saveItem(savedSummary,"ACTUAL_WORK_MINUTES",worked,null);
            LocalDate employeeStart=e.getHireDate().isAfter(first)?e.getHireDate():first;
            LocalDate employeeEnd=e.getTerminationDate()!=null&&e.getTerminationDate().isBefore(ym.atEndOfMonth())?e.getTerminationDate():ym.atEndOfMonth();
            int expected=expectedMinutes(e.getEmployeeId(),employeeStart,employeeEnd);saveItem(savedSummary,"EXPECTED_WORK_MINUTES",expected,null);
            int totalLeaveMinutes=0;
            Map<String,Integer> leaveGroups=new TreeMap<>();
            Map<String,java.math.BigDecimal> leaveRatios=new HashMap<>();
            for(LeaveRequest lr:leaves.findApprovedLeavesInPeriod(e.getEmployeeId(),startUtc,endUtc)){
                LocalDateTime clipStart=lr.getStartAt().isAfter(startUtc)?lr.getStartAt():startUtc;
                LocalDateTime clipEnd=lr.getEndAt().isBefore(endUtc)?lr.getEndAt():endUtc;
                int mins=leaveService.calculateLeaveMinutes(e.getEmployeeId(),toTaipei(clipStart),toTaipei(clipEnd)).getCalculatedMinutes();
                totalLeaveMinutes+=mins;
                String code="LEAVE_"+lr.getLeaveType().getLeaveTypeCode();
                leaveGroups.merge(code,mins,Integer::sum);leaveRatios.put(code,lr.getLeaveType().getPaidRatio());
            }
            leaveGroups.forEach((code,mins)->saveItem(savedSummary,code,mins,leaveRatios.get(code)));
            saveItem(savedSummary,"APPROVED_LEAVE_MINUTES",totalLeaveMinutes,null);
            saveItem(savedSummary,"UNACCOUNTED_MINUTES",Math.max(0,expected-worked-totalLeaveMinutes),null);
            Map<String,Integer> overtimeGroups=new TreeMap<>();
            for(OvertimeRequest ot:overtimes.findApprovedOvertimesInPeriod(e.getEmployeeId(),startUtc,endUtc)){
                String code="OVERTIME_"+ot.getOvertimeType();
                overtimeGroups.merge(code,ot.getApprovedMinutes()==null?0:ot.getApprovedMinutes(),Integer::sum);
            }
            overtimeGroups.forEach((code,mins)->saveItem(savedSummary,code,mins,null));
            created++;
        }
        Map<String,Object> result=new LinkedHashMap<>();result.put("period",ym.toString());result.put("createdEmployees",created);result.put("alreadyFinalizedEmployees",skipped);result.put("status","FINALIZED");
        result.put("contract","B-to-C: employeeId, YearMonth -> summaryId, revisionNo, categorized minutes, paidRatioSnapshot");return result;
    }

    @Transactional(readOnly=true)
    public List<Map<String,Object>> currentSummaries(YearMonth ym){
        List<Map<String,Object>> out=new ArrayList<>();
        for(AttendanceSummary s:summaries.findByPeriodStartAndIsCurrentTrueOrderByEmployee_EmployeeIdAsc(ym.atDay(1))){
            Map<String,Object> m=new LinkedHashMap<>();m.put("summaryId",s.getSummaryId());m.put("employeeId",s.getEmployee().getEmployeeId());
            m.put("employeeNo",s.getEmployee().getEmployeeNo());m.put("employeeName",s.getEmployee().getFullName());m.put("period",ym.toString());m.put("revisionNo",s.getRevisionNo());m.put("status",s.getStatus());
            m.put("items",items.findBySummary_SummaryIdOrderBySummaryItemIdAsc(s.getSummaryId()).stream().map(i->{Map<String,Object>x=new LinkedHashMap<>();x.put("itemCode",i.getItemCode());x.put("minutes",i.getMinutes());x.put("paidRatioSnapshot",i.getPaidRatioSnapshot());return x;}).toList());out.add(m);
        }return out;
    }
    private int expectedMinutes(Long employeeId,LocalDate start,LocalDate end){
        Map<LocalDate,WorkCalendar> calendar=calendars.findByWorkDateBetween(start,end).stream().collect(Collectors.toMap(WorkCalendar::getWorkDate,x->x));
        int total=0;for(LocalDate d=start;!d.isAfter(end);d=d.plusDays(1)){
            WorkCalendar wc=calendar.get(d);boolean workday=wc!=null?Boolean.TRUE.equals(wc.getIsWorkday()):d.getDayOfWeek().getValue()<6;if(!workday)continue;
            var a=assignments.findEffectiveAssignment(employeeId,d);if(a.isPresent()){Shift sh=a.get().getShift();total+=java.time.Duration.between(sh.getStartTime(),sh.getEndTime()).toMinutes()-(sh.getBreakMinutes()==null?0:sh.getBreakMinutes());}
        }return total;
    }
    private void saveItem(AttendanceSummary s,String code,int minutes,java.math.BigDecimal ratio){
        Optional<AttendanceSummaryItem> existing=items.findBySummary_SummaryIdAndItemCode(s.getSummaryId(),code);if(existing.isPresent())return;
        AttendanceSummaryItem i=new AttendanceSummaryItem();i.setSummary(s);i.setItemCode(code);i.setMinutes(Math.max(0,minutes));i.setPaidRatioSnapshot(ratio);items.save(i);
    }
    private LocalDateTime toTaipei(LocalDateTime utc){return utc.atZone(ZoneOffset.UTC).withZoneSameInstant(LeaveService.TAIPEI_ZONE).toLocalDateTime();}
    private LocalDateTime utc(LocalDateTime taipei){return taipei.atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();}
}
