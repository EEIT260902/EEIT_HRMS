package com.eeit.hrms.attendance.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.eeit.hrms.attendance.dto.OvertimeApplyRequest;
import com.eeit.hrms.attendance.dto.OvertimeRequestDto;
import com.eeit.hrms.attendance.entity.OvertimeRequest;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.attendance.repository.LeaveRequestRepository;
import com.eeit.hrms.attendance.repository.OvertimeRequestRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@Service
public class OvertimeService {
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Set<String> TYPES = Set.of("WEEKDAY", "REST_DAY", "HOLIDAY");
    private final OvertimeRequestRepository overtimeRepository;
    private final EmployeeShiftAssignmentRepository employeeLockRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRepository;

    public OvertimeService(OvertimeRequestRepository overtimeRepository,
            EmployeeShiftAssignmentRepository employeeLockRepository,
            EmployeeRepository employeeRepository, LeaveRequestRepository leaveRepository) {
        this.overtimeRepository=overtimeRepository; this.employeeLockRepository=employeeLockRepository;
        this.employeeRepository=employeeRepository; this.leaveRepository=leaveRepository;
    }

    @Transactional
    public OvertimeRequestDto submit(Long employeeId, OvertimeApplyRequest request) {
        Employee employee = employeeLockRepository.findEmployeeByIdForUpdate(employeeId)
                .orElseThrow(() -> new BusinessException("找不到員工資料"));
        if (request.getStartAt()==null || request.getEndAt()==null || !request.getEndAt().isAfter(request.getStartAt()))
            throw new BusinessException("加班結束時間必須晚於開始時間");
        if (!java.time.YearMonth.from(request.getStartAt()).equals(java.time.YearMonth.from(request.getEndAt().minusNanos(1))))
            throw new BusinessException("跨月份加班請拆成不同月份申請");
        long mins=Duration.between(request.getStartAt(), request.getEndAt()).toMinutes();
        if (mins<=0 || mins>12*60) throw new BusinessException("單次加班須介於 1 分鐘至 12 小時");
        String type=request.getOvertimeType().trim().toUpperCase();
        if (!TYPES.contains(type)) throw new BusinessException("加班類型僅允許平日、休息日或國定假日");
        LocalDateTime startUtc=request.getStartAt().atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        LocalDateTime endUtc=request.getEndAt().atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        if (overtimeRepository.existsOverlappingOvertime(employeeId,startUtc,endUtc,List.of("PENDING","APPROVED"),null))
            throw new BusinessException("此加班時段與既有待審或已核准申請重疊");
        if (leaveRepository.existsOverlappingLeave(employeeId,startUtc,endUtc,List.of("PENDING","APPROVED"),null))
            throw new BusinessException("此時段已有待審或已核准請假，不可重複申請加班");
        LocalDateTime monthStart=request.getStartAt().toLocalDate().withDayOfMonth(1).atStartOfDay()
                .atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        LocalDateTime monthEnd=request.getStartAt().toLocalDate().withDayOfMonth(1).plusMonths(1).atStartOfDay()
                .atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        long committed=overtimeRepository.sumCommittedMinutesInMonth(employeeId,monthStart,monthEnd);
        if (committed+mins>46*60) throw new BusinessException("本月加班申請將超過 46 小時上限（已核准及待審合計 " + hours(committed) + "）");
        OvertimeRequest entity=new OvertimeRequest(); entity.setEmployee(employee); entity.setStartAt(startUtc); entity.setEndAt(endUtc);
        entity.setRequestedMinutes((int)mins); entity.setOvertimeType(type); entity.setReason(request.getReason().trim()); entity.setStatus("PENDING");
        return toDto(overtimeRepository.save(entity));
    }

    @Transactional(readOnly=true)
    public java.util.Map<String,Object> monthlyUsage(Long employeeId, java.time.YearMonth month) {
        java.time.YearMonth ym=month==null?java.time.YearMonth.now(LeaveService.TAIPEI_ZONE):month;
        LocalDateTime start=ym.atDay(1).atStartOfDay().atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        LocalDateTime end=ym.plusMonths(1).atDay(1).atStartOfDay().atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
        long committed=overtimeRepository.sumCommittedMinutesInMonth(employeeId,start,end);
        java.util.Map<String,Object> out=new java.util.LinkedHashMap<>();out.put("month",ym.toString());out.put("committedMinutes",committed);out.put("limitMinutes",46*60);out.put("remainingMinutes",Math.max(0,46*60-committed));out.put("committedHours",String.format("%d 小時 %02d 分",committed/60,committed%60));return out;
    }

    @Transactional(readOnly=true)
    public List<OvertimeRequestDto> mine(Long employeeId) {
        return overtimeRepository.findByEmployee_EmployeeIdOrderByStartAtDesc(employeeId).stream().map(this::toDto).toList();
    }
    @Transactional(readOnly=true)
    public List<OvertimeRequestDto> pending(Long managerId) {
        return overtimeRepository.findByManagerAndStatus(managerId,"PENDING").stream().map(this::toDto).toList();
    }
    @Transactional
    public OvertimeRequestDto cancel(Long employeeId, Long id) {
        OvertimeRequest r=overtimeRepository.findById(id).orElseThrow(()->new BusinessException("找不到加班申請"));
        if (!r.getEmployee().getEmployeeId().equals(employeeId)) throw new BusinessException("不可撤銷他人的加班申請");
        if (!"PENDING".equals(r.getStatus()) && !"DRAFT".equals(r.getStatus())) throw new BusinessException("僅待審或草稿可撤銷");
        r.setStatus("CANCELLED"); r.setDecisionNote("申請人自行撤銷"); return toDto(overtimeRepository.save(r));
    }
    @Transactional
    public OvertimeRequestDto decide(Long managerId, Long id, boolean approve, String note) {
        OvertimeRequest r=overtimeRepository.findById(id).orElseThrow(()->new BusinessException("找不到加班申請"));
        Employee applicant=employeeLockRepository.findEmployeeByIdForUpdate(r.getEmployee().getEmployeeId())
                .orElseThrow(()->new BusinessException("找不到申請人員工資料"));
        if (applicant.getEmployeeId().equals(managerId) || applicant.getManager()==null || !applicant.getManager().getEmployeeId().equals(managerId))
            throw new BusinessException("僅直屬主管可審核部屬加班，且不可審核自己的申請");
        if (!"PENDING".equals(r.getStatus())) throw new BusinessException("此加班申請已非待審狀態");
        if (!approve && (note==null || note.isBlank())) throw new BusinessException("駁回時必須填寫原因");
        Employee manager=employeeRepository.findById(managerId).orElseThrow(()->new BusinessException("找不到主管資料"));
        if (approve) {
            LocalDateTime localMonthStart=toTaipei(r.getStartAt()).toLocalDate().withDayOfMonth(1).atStartOfDay();
            LocalDateTime monthStart=localMonthStart.atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
            LocalDateTime monthEnd=localMonthStart.plusMonths(1).atZone(LeaveService.TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
            long committed=overtimeRepository.sumCommittedMinutesInMonth(applicant.getEmployeeId(),monthStart,monthEnd);
            // 待審申請本身已納入總數；再次核准不增加總量，只設定核准分鐘。
            if (committed>46*60) throw new BusinessException("申請人本月加班總量已超過 46 小時，不能核准");
            r.setApprovedMinutes(r.getRequestedMinutes()); r.setStatus("APPROVED");
        } else { r.setApprovedMinutes(0); r.setStatus("REJECTED"); }
        r.setDecidedBy(manager); r.setDecidedAt(LocalDateTime.now(ZoneOffset.UTC)); r.setDecisionNote(note==null?null:note.trim());
        return toDto(overtimeRepository.save(r));
    }

    private OvertimeRequestDto toDto(OvertimeRequest r) {
        OvertimeRequestDto d=new OvertimeRequestDto(); d.setOvertimeRequestId(r.getOvertimeRequestId());
        d.setEmployeeId(r.getEmployee().getEmployeeId()); d.setEmployeeNo(r.getEmployee().getEmployeeNo()); d.setEmployeeName(r.getEmployee().getFullName());
        d.setStartAtDisplay(toTaipei(r.getStartAt()).format(DISPLAY)); d.setEndAtDisplay(toTaipei(r.getEndAt()).format(DISPLAY));
        d.setOvertimeType(r.getOvertimeType()); d.setReason(r.getReason()); d.setRequestedMinutes(r.getRequestedMinutes()); d.setApprovedMinutes(r.getApprovedMinutes());
        d.setRequestedHoursDisplay(hours(r.getRequestedMinutes())); d.setApprovedHoursDisplay(r.getApprovedMinutes()==null?"-":hours(r.getApprovedMinutes()));
        d.setStatus(r.getStatus()); d.setStatusLabel(switch(r.getStatus()){case "PENDING"->"待審核";case "APPROVED"->"已核准";case "REJECTED"->"已駁回";case "CANCELLED"->"已撤銷";default->"草稿";}); d.setDecisionNote(r.getDecisionNote()); return d;
    }
    private LocalDateTime toTaipei(LocalDateTime utc){return utc.atZone(ZoneOffset.UTC).withZoneSameInstant(LeaveService.TAIPEI_ZONE).toLocalDateTime();}
    private String hours(long m){return String.format("%d 小時 %02d 分",m/60,m%60);}
}
