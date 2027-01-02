package com.eeit.hrms.attendance.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eeit.hrms.attendance.dto.EmployeeOptionDto;
import com.eeit.hrms.attendance.dto.LeaveBalanceAllocationRequest;
import com.eeit.hrms.attendance.dto.LeaveBalanceAllocationResultDto;
import com.eeit.hrms.attendance.dto.LeaveBalanceManagementDto;
import com.eeit.hrms.attendance.dto.LeaveApplyRequest;
import com.eeit.hrms.attendance.dto.LeaveBalanceDto;
import com.eeit.hrms.attendance.dto.LeaveCalculationDto;
import com.eeit.hrms.attendance.dto.LeaveRequestDto;
import com.eeit.hrms.attendance.dto.LeaveTypeSaveRequest;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;
import com.eeit.hrms.attendance.entity.LeaveApproval;
import com.eeit.hrms.attendance.entity.LeaveBalance;
import com.eeit.hrms.attendance.entity.LeaveRequest;
import com.eeit.hrms.attendance.entity.LeaveType;
import com.eeit.hrms.attendance.entity.Shift;
import com.eeit.hrms.attendance.entity.WorkCalendar;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.attendance.repository.LeaveApprovalRepository;
import com.eeit.hrms.attendance.repository.LeaveBalanceRepository;
import com.eeit.hrms.attendance.repository.LeaveRequestRepository;
import com.eeit.hrms.attendance.repository.LeaveTypeRepository;
import com.eeit.hrms.attendance.repository.OvertimeRequestRepository;
import com.eeit.hrms.attendance.repository.WorkCalendarRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@Service
public class LeaveService {

    public static final ZoneId TAIPEI_ZONE = ZoneId.of("Asia/Taipei");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveApprovalRepository leaveApprovalRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    private final WorkCalendarRepository workCalendarRepository;
    private final OvertimeRequestRepository overtimeRequestRepository;

    public LeaveService(
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            LeaveApprovalRepository leaveApprovalRepository,
            EmployeeRepository employeeRepository,
            EmployeeShiftAssignmentRepository shiftAssignmentRepository,
            WorkCalendarRepository workCalendarRepository,
            OvertimeRequestRepository overtimeRequestRepository) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveApprovalRepository = leaveApprovalRepository;
        this.employeeRepository = employeeRepository;
        this.shiftAssignmentRepository = shiftAssignmentRepository;
        this.workCalendarRepository = workCalendarRepository;
        this.overtimeRequestRepository = overtimeRequestRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaveType> getActiveLeaveTypes() {
        return leaveTypeRepository.findByIsActiveTrueOrderByLeaveTypeIdAsc();
    }

    /** [B-01] 管理端查詢全部假別，包含已停用項目。 */
    @Transactional(readOnly = true)
    public List<LeaveType> getAllLeaveTypes() {
        return leaveTypeRepository.findAll().stream()
                .sorted((a, b) -> a.getLeaveTypeId().compareTo(b.getLeaveTypeId()))
                .toList();
    }

    /** [B-01] 新增假別。 */
    @Transactional
    public LeaveType createLeaveType(LeaveTypeSaveRequest request) {
        String code = normalizeLeaveTypeCode(request.getLeaveTypeCode());
        if (leaveTypeRepository.existsByLeaveTypeCode(code)) {
            throw new BusinessException("假別代碼「" + code + "」已存在");
        }
        LeaveType entity = new LeaveType();
        applyLeaveTypeValues(entity, request, code);
        entity.setIsActive(true);
        return leaveTypeRepository.save(entity);
    }

    /** [B-01] 修改假別資料；啟用狀態由獨立狀態 API 管理。 */
    @Transactional
    public LeaveType updateLeaveType(Long id, LeaveTypeSaveRequest request) {
        LeaveType entity = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("找不到假別 ID: " + id));
        String code = normalizeLeaveTypeCode(request.getLeaveTypeCode());
        leaveTypeRepository.findByLeaveTypeCode(code).ifPresent(existing -> {
            if (!existing.getLeaveTypeId().equals(id)) {
                throw new BusinessException("假別代碼「" + code + "」已被其他假別使用");
            }
        });
        if (entity.getPaidRatio() != null
                && entity.getPaidRatio().compareTo(request.getPaidRatio()) != 0
                && (leaveRequestRepository.existsByLeaveType_LeaveTypeId(id)
                    || leaveBalanceRepository.existsByLeaveType_LeaveTypeId(id))) {
            throw new BusinessException("此假別已有請假或額度紀錄，為保留歷史給薪規則，不可直接修改給薪比例；請另建新假別");
        }
        applyLeaveTypeValues(entity, request, code);
        return leaveTypeRepository.save(entity);
    }

    /** [B-01] 啟用或停用假別。既有假單與額度資料不會被刪除。 */
    @Transactional
    public LeaveType setLeaveTypeActive(Long id, boolean active) {
        LeaveType entity = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("找不到假別 ID: " + id));
        entity.setIsActive(active);
        return leaveTypeRepository.save(entity);
    }

    private String normalizeLeaveTypeCode(String value) {
        String code = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (code.isBlank()) throw new BusinessException("請輸入假別代碼");
        return code;
    }

    private void applyLeaveTypeValues(LeaveType entity, LeaveTypeSaveRequest request, String code) {
        if (request.getPaidRatio() == null || request.getPaidRatio().compareTo(BigDecimal.ZERO) < 0
                || request.getPaidRatio().compareTo(BigDecimal.ONE) > 0) {
            throw new BusinessException("給薪比例必須介於 0 到 1 之間");
        }
        entity.setLeaveTypeCode(code);
        entity.setLeaveTypeName(request.getLeaveTypeName().trim());
        entity.setPaidRatio(request.getPaidRatio());
        entity.setRequiresBalance(request.getRequiresBalance());
    }

    /**
     * [B-08] 查詢個人年度假別額度
     */
    @Transactional(readOnly = true)
    public List<LeaveBalanceDto> getPersonalBalances(Long employeeId, Integer year) {
        short targetYear = (year != null)
                ? year.shortValue()
                : (short) LocalDate.now(TAIPEI_ZONE).getYear();

        List<LeaveBalance> balances = leaveBalanceRepository.findByEmployeeAndYear(employeeId, targetYear);
        Map<Long, LeaveBalance> balanceMap = new HashMap<>();
        for (LeaveBalance lb : balances) {
            balanceMap.put(lb.getLeaveType().getLeaveTypeId(), lb);
        }

        List<LeaveType> activeTypes = leaveTypeRepository.findByIsActiveTrueOrderByLeaveTypeIdAsc();
        List<LeaveBalanceDto> result = new ArrayList<>();

        for (LeaveType lt : activeTypes) {
            LeaveBalance lb = balanceMap.get(lt.getLeaveTypeId());
            LeaveBalanceDto dto = new LeaveBalanceDto();
            dto.setLeaveTypeId(lt.getLeaveTypeId());
            dto.setLeaveTypeCode(lt.getLeaveTypeCode());
            dto.setLeaveTypeName(lt.getLeaveTypeName());
            dto.setPaidRatio(lt.getPaidRatio());
            dto.setRequiresBalance(lt.getRequiresBalance());
            dto.setBalanceYear(targetYear);

            if (lb != null) {
                dto.setLeaveBalanceId(lb.getLeaveBalanceId());
                int alloc = lb.getAllocatedMinutes();
                int used = lb.getUsedMinutes();
                LocalDateTime yearStart = toUtc(LocalDate.of(targetYear, 1, 1).atStartOfDay());
                LocalDateTime yearEnd = toUtc(LocalDate.of(targetYear + 1, 1, 1).atStartOfDay());
                int pending = leaveRequestRepository.sumPendingMinutes(employeeId, lt.getLeaveTypeId(), yearStart, yearEnd).intValue();
                int rem = Math.max(0, alloc - used - pending);
                dto.setPendingMinutes(pending);
                dto.setPendingHoursDisplay(formatHours(pending));
                dto.setAllocatedMinutes(alloc);
                dto.setUsedMinutes(used);
                dto.setRemainingMinutes(rem);
                dto.setAllocatedHoursDisplay(formatHours(alloc));
                dto.setUsedHoursDisplay(formatHours(used));
                dto.setRemainingHoursDisplay(formatHours(rem));
            } else {
                dto.setAllocatedMinutes(0);
                dto.setUsedMinutes(0);
                dto.setRemainingMinutes(0);
                dto.setPendingMinutes(0);
                dto.setPendingHoursDisplay("0.0 小時");
                dto.setAllocatedHoursDisplay(Boolean.TRUE.equals(lt.getRequiresBalance()) ? "0.0 小時" : "依規定申請");
                dto.setUsedHoursDisplay("0.0 小時");
                dto.setRemainingHoursDisplay(Boolean.TRUE.equals(lt.getRequiresBalance()) ? "0.0 小時" : "不限額度");
            }
            result.add(dto);
        }
        return result;
    }

    /** [B-02] 管理端可配發額度的員工清單。 */
    @Transactional(readOnly = true)
    public List<EmployeeOptionDto> getAllocationEmployees() {
        return employeeRepository.findAllActiveWithDetails().stream()
                .map(e -> new EmployeeOptionDto(e.getEmployeeId(), e.getEmployeeNo(), e.getFullName(),
                        e.getDepartment().getDepartmentName(), e.getPosition().getPositionName()))
                .toList();
    }

    /** [B-02] 查詢某年度、某假別已設定的員工額度。 */
    @Transactional(readOnly = true)
    public List<LeaveBalanceManagementDto> getManagedBalances(Long leaveTypeId, Short year) {
        return leaveBalanceRepository.findManagementRows(leaveTypeId, year).stream()
                .map(lb -> new LeaveBalanceManagementDto(lb.getLeaveBalanceId(),
                        lb.getEmployee().getEmployeeId(), lb.getEmployee().getEmployeeNo(),
                        lb.getEmployee().getFullName(), lb.getEmployee().getDepartment().getDepartmentName(),
                        lb.getEmployee().getPosition().getPositionName(), lb.getLeaveType().getLeaveTypeId(),
                        lb.getLeaveType().getLeaveTypeCode(), lb.getLeaveType().getLeaveTypeName(),
                        lb.getBalanceYear(), lb.getAllocatedMinutes(), lb.getUsedMinutes(),
                        Math.max(0, lb.getAllocatedMinutes() - lb.getUsedMinutes())))
                .toList();
    }

    /** [B-02] 批次配發年度額度；不允許把額度調低到已使用分鐘以下。 */
    @Transactional
    public LeaveBalanceAllocationResultDto allocateBalances(LeaveBalanceAllocationRequest request) {
        if (request.getBalanceYear() < 1900 || request.getBalanceYear() > 9999)
            throw new BusinessException("額度年度必須介於 1900 到 9999");
        if (request.getDays() == null || request.getDays().signum() < 0)
            throw new BusinessException("配發天數不可小於 0");
        final int allocatedMinutes;
        try {
            allocatedMinutes = request.getDays().multiply(BigDecimal.valueOf(480))
                    .setScale(0, RoundingMode.HALF_UP).intValueExact();
        } catch (ArithmeticException ex) {
            throw new BusinessException("配發天數超出可處理範圍");
        }
        if (allocatedMinutes > 2_000_000)
            throw new BusinessException("配發額度超出允許範圍");

        LeaveType leaveType = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("找不到指定假別"));
        if (!Boolean.TRUE.equals(leaveType.getIsActive()))
            throw new BusinessException("停用中的假別不可配發額度");
        if (!Boolean.TRUE.equals(leaveType.getRequiresBalance()))
            throw new BusinessException("此假別設定為不限額度，不需要配發年度額度");

        List<Long> employeeIds = request.getEmployeeIds().stream().distinct().toList();
        if (employeeIds.isEmpty() || employeeIds.size() > 500)
            throw new BusinessException("單次批次配發需選擇 1 至 500 位員工");
        Map<Long, Employee> employeeMap = employeeRepository.findAllById(employeeIds).stream()
                .collect(Collectors.toMap(Employee::getEmployeeId, e -> e));
        if (employeeMap.size() != employeeIds.size())
            throw new BusinessException("部分員工資料不存在，請重新整理員工清單");

        int created = 0, updated = 0;
        for (Long employeeId : employeeIds) {
            Employee employee = employeeMap.get(employeeId);
            if (List.of("TERMINATED", "RETIRED").contains(employee.getEmploymentStatus()))
                throw new BusinessException("員工 " + employee.getEmployeeNo() + " 已離職或退休，不可配發額度");
            LeaveBalance balance = leaveBalanceRepository
                    .findByEmployee_EmployeeIdAndLeaveType_LeaveTypeIdAndBalanceYear(
                            employeeId, leaveType.getLeaveTypeId(), request.getBalanceYear()).orElse(null);
            if (balance == null) {
                balance = new LeaveBalance();
                balance.setEmployee(employee);
                balance.setLeaveType(leaveType);
                balance.setBalanceYear(request.getBalanceYear());
                balance.setUsedMinutes(0);
                created++;
            } else {
                if (allocatedMinutes < balance.getUsedMinutes())
                    throw new BusinessException("員工 " + employee.getEmployeeNo() + " 已使用額度，配發後總額不可低於已使用分鐘");
                updated++;
            }
            balance.setAllocatedMinutes(allocatedMinutes);
            leaveBalanceRepository.save(balance);
        }
        return new LeaveBalanceAllocationResultDto(employeeIds.size(), created, updated, allocatedMinutes);
    }

    /**
     * [B-09] 自動試算請假分鐘數（依員工排班上下班時間、扣除休息時間並跳過非工作日）
     */
    @Transactional(readOnly = true)
    public LeaveCalculationDto calculateLeaveMinutes(Long employeeId, LocalDateTime startTaipei, LocalDateTime endTaipei) {
        if (startTaipei == null || endTaipei == null || !endTaipei.isAfter(startTaipei)) {
            throw new BusinessException("結束時間必須晚於開始時間");
        }

        LocalDate startDate = startTaipei.toLocalDate();
        LocalDate endDate = endTaipei.toLocalDate();

        if (Duration.between(startTaipei, endTaipei).toDays() > 60) {
            throw new BusinessException("單次請假區間不可超過 60 天");
        }

        Map<LocalDate, WorkCalendar> calendarMap = workCalendarRepository
                .findByWorkDateBetween(startDate, endDate)
                .stream()
                .collect(Collectors.toMap(WorkCalendar::getWorkDate, wc -> wc));

        int totalMinutes = 0;
        int workDaysCount = 0;

        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            if (!isWorkday(d, calendarMap)) {
                continue;
            }

            Shift shift = resolveShiftForDate(employeeId, d);
            if (shift == null) {
                throw new BusinessException("日期 " + d + " 尚未設定有效班別，無法準確試算請假工時");
            }
            LocalTime shiftStart = shift.getStartTime();
            LocalTime shiftEnd = shift.getEndTime();
            int breakMins = shift.getBreakMinutes() == null ? 0 : shift.getBreakMinutes();

            LocalDateTime dayWorkStart = LocalDateTime.of(d, shiftStart);
            LocalDateTime dayWorkEnd = LocalDateTime.of(d, shiftEnd);

            LocalDateTime overlapStart = startTaipei.isAfter(dayWorkStart) ? startTaipei : dayWorkStart;
            LocalDateTime overlapEnd = endTaipei.isBefore(dayWorkEnd) ? endTaipei : dayWorkEnd;

            if (overlapEnd.isAfter(overlapStart)) {
                int rawMins = (int) Duration.between(overlapStart, overlapEnd).toMinutes();
                int fullShiftMins = (int) Duration.between(dayWorkStart, dayWorkEnd).toMinutes();

                // 若涵蓋午休時段（預設 12:00-13:00）或跨滿整班，按比例扣除休息分鐘
                LocalDateTime breakStart = LocalDateTime.of(d, LocalTime.of(12, 0));
                LocalDateTime breakEnd = breakStart.plusMinutes(breakMins);
                int breakOverlap = 0;
                if (breakMins > 0 && overlapEnd.isAfter(breakStart) && overlapStart.isBefore(breakEnd)) {
                    LocalDateTime bStart = overlapStart.isAfter(breakStart) ? overlapStart : breakStart;
                    LocalDateTime bEnd = overlapEnd.isBefore(breakEnd) ? overlapEnd : breakEnd;
                    if (bEnd.isAfter(bStart)) {
                        breakOverlap = (int) Duration.between(bStart, bEnd).toMinutes();
                    }
                } else if (rawMins >= fullShiftMins && breakMins > 0) {
                    breakOverlap = breakMins;
                }

                int netMins = Math.max(0, rawMins - breakOverlap);
                if (netMins > 0) {
                    totalMinutes += netMins;
                    workDaysCount++;
                }
            }
        }

        String note = workDaysCount > 0
                ? String.format("共計 %d 個工作日，已自動排除假日與休息時段", workDaysCount)
                : "所選區間內無有效工作日（請確認是否為週末或國定假日）";

        return new LeaveCalculationDto(totalMinutes, formatHours(totalMinutes), note);
    }

    /**
     * [B-09] 送出請假申請
     */
    @Transactional
    public LeaveRequestDto applyLeave(Long employeeId, LeaveApplyRequest req) {
        Employee employee = shiftAssignmentRepository.findEmployeeByIdForUpdate(employeeId)
                .orElseThrow(() -> new BusinessException("找不到員工資料"));

        LeaveType leaveType = leaveTypeRepository.findById(req.getLeaveTypeId())
                .orElseThrow(() -> new BusinessException("找不到指定的假別"));

        if (!Boolean.TRUE.equals(leaveType.getIsActive())) {
            throw new BusinessException("該假別目前已停用，無法申請");
        }

        LeaveCalculationDto calc = calculateLeaveMinutes(employeeId, req.getStartAt(), req.getEndAt());
        int requestedMinutes = calc.getCalculatedMinutes();
        if (requestedMinutes <= 0) {
            throw new BusinessException("計算出的有效請假工時為 0 分鐘，請確認請假時段是否落在班別工作時間內");
        }

        if (req.getStartAt().getYear() != req.getEndAt().getYear()) {
            throw new BusinessException("跨年度請假請分年度拆成兩張申請單");
        }
        LocalDateTime startUtc = toUtc(req.getStartAt());
        LocalDateTime endUtc = toUtc(req.getEndAt());

        // 檢查是否與既有 PENDING / APPROVED 請假重疊
        boolean overlapping = leaveRequestRepository.existsOverlappingLeave(
                employeeId, startUtc, endUtc, Arrays.asList("PENDING", "APPROVED"), null);
        if (overlapping) {
            throw new BusinessException("所選時段與您已送出或已核准的請假單時間重疊");
        }
        if (overtimeRequestRepository.existsOverlappingOvertime(employeeId, startUtc, endUtc, Arrays.asList("PENDING", "APPROVED"), null)) {
            throw new BusinessException("所選時段與您已送出或已核准的加班申請重疊");
        }

        // 若假別需要額度，檢查當年度剩餘額度（含待審核佔用）
        if (Boolean.TRUE.equals(leaveType.getRequiresBalance())) {
            short leaveYear = (short) req.getStartAt().getYear();
            LeaveBalance balance = leaveBalanceRepository
                    .findForUpdate(employeeId, leaveType.getLeaveTypeId(), leaveYear)
                    .orElseThrow(() -> new BusinessException("您尚未配發 " + leaveYear + " 年度「" + leaveType.getLeaveTypeName() + "」額度"));
            LocalDateTime yearStart = toUtc(LocalDate.of(leaveYear, 1, 1).atStartOfDay());
            LocalDateTime yearEnd = toUtc(LocalDate.of(leaveYear + 1, 1, 1).atStartOfDay());
            long pendingMinutes = leaveRequestRepository.sumPendingMinutes(employeeId, leaveType.getLeaveTypeId(), yearStart, yearEnd);
            long available = (long) balance.getAllocatedMinutes() - balance.getUsedMinutes() - pendingMinutes;
            if (requestedMinutes > available) {
                throw new BusinessException(String.format("「%s」剩餘額度不足（剩餘 %s，本次申請 %s）",
                        leaveType.getLeaveTypeName(), formatHours(available), formatHours(requestedMinutes)));
            }
        }

        LeaveRequest entity = new LeaveRequest();
        entity.setEmployee(employee);
        entity.setLeaveType(leaveType);
        entity.setStartAt(startUtc);
        entity.setEndAt(endUtc);
        entity.setRequestedMinutes(requestedMinutes);
        entity.setReason(req.getReason().trim());
        entity.setStatus("PENDING");

        LeaveRequest saved = leaveRequestRepository.save(entity);
        return toDto(saved, null);
    }

    /**
     * [B-10] 員工撤銷待審核請假單
     */
    @Transactional
    public LeaveRequestDto cancelLeave(Long employeeId, Long leaveRequestId) {
        LeaveRequest lr = leaveRequestRepository.findById(leaveRequestId)
                .orElseThrow(() -> new BusinessException("找不到該筆請假申請"));

        if (!lr.getEmployee().getEmployeeId().equals(employeeId)) {
            throw new BusinessException("無權撤銷他人的請假申請");
        }

        if (!"PENDING".equals(lr.getStatus()) && !"DRAFT".equals(lr.getStatus())) {
            throw new BusinessException("僅「待審核」或「草稿」狀態的假單可自行撤銷");
        }

        lr.setStatus("CANCELLED");
        LeaveRequest saved = leaveRequestRepository.save(lr);

        LeaveApproval approval = new LeaveApproval();
        approval.setLeaveRequest(saved);
        approval.setApprover(lr.getEmployee());
        approval.setDecision("CANCELLED");
        approval.setDecisionNote("申請人自行撤銷假單");
        leaveApprovalRepository.save(approval);

        return toDto(saved, "申請人自行撤銷假單");
    }

    /**
     * [B-12 / B-13] 主管核准或駁回部屬請假申請
     */
    @Transactional
    public LeaveRequestDto decideLeave(Long approverEmployeeId, Long leaveRequestId, boolean approved, String decisionNote) {
        LeaveRequest lr = leaveRequestRepository.findById(leaveRequestId)
                .orElseThrow(() -> new BusinessException("找不到該筆請假申請"));

        Employee applicant = shiftAssignmentRepository.findEmployeeByIdForUpdate(lr.getEmployee().getEmployeeId())
                .orElseThrow(() -> new BusinessException("找不到申請人員工資料"));
        if (applicant.getEmployeeId().equals(approverEmployeeId)) {
            throw new BusinessException("不可審核自己的請假申請");
        }

        if (applicant.getManager() == null || !applicant.getManager().getEmployeeId().equals(approverEmployeeId)) {
            throw new BusinessException("您非該員工的直屬主管，無權審核此假單");
        }

        if (!"PENDING".equals(lr.getStatus())) {
            throw new BusinessException("此假單目前狀態為「" + mapStatusLabel(lr.getStatus()) + "」，無法重複審核");
        }

        Employee approver = employeeRepository.findById(approverEmployeeId)
                .orElseThrow(() -> new BusinessException("找不到審核主管員工資料"));

        if (approved) {
            LeaveType lt = lr.getLeaveType();
            if (Boolean.TRUE.equals(lt.getRequiresBalance())) {
                short year = (short) toTaipei(lr.getStartAt()).getYear();
                LeaveBalance balance = leaveBalanceRepository
                        .findForUpdate(applicant.getEmployeeId(), lt.getLeaveTypeId(), year)
                        .orElseThrow(() -> new BusinessException("申請人缺少對應年度假別額度紀錄"));

                int remaining = balance.getAllocatedMinutes() - balance.getUsedMinutes();
                if (lr.getRequestedMinutes() > remaining) {
                    throw new BusinessException("申請人剩餘假別額度不足，無法核准此假單");
                }
                balance.setUsedMinutes(balance.getUsedMinutes() + lr.getRequestedMinutes());
                leaveBalanceRepository.save(balance);
            }
            lr.setStatus("APPROVED");
        } else {
            if (decisionNote == null || decisionNote.isBlank()) {
                throw new BusinessException("駁回請假申請時請填寫駁回原因");
            }
            lr.setStatus("REJECTED");
        }

        LeaveRequest saved = leaveRequestRepository.save(lr);

        LeaveApproval approval = new LeaveApproval();
        approval.setLeaveRequest(saved);
        approval.setApprover(approver);
        approval.setDecision(approved ? "APPROVED" : "REJECTED");
        approval.setDecisionNote(decisionNote != null ? decisionNote.trim() : null);
        leaveApprovalRepository.save(approval);

        return toDto(saved, approval.getDecisionNote());
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> getMyLeaveRequests(Long employeeId) {
        return leaveRequestRepository.findByEmployeeWithType(employeeId)
                .stream()
                .map(lr -> {
                    String note = findLatestDecisionNote(lr.getLeaveRequestId());
                    return toDto(lr, note);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestDto> getPendingApprovalsForManager(Long managerId) {
        return leaveRequestRepository.findByManagerAndStatus(managerId, "PENDING")
                .stream()
                .map(lr -> toDto(lr, null))
                .collect(Collectors.toList());
    }

    private String findLatestDecisionNote(Long leaveRequestId) {
        List<LeaveApproval> logs = leaveApprovalRepository.findByLeaveRequest_LeaveRequestIdOrderByDecidedAtDesc(leaveRequestId);
        return logs.isEmpty() ? null : logs.get(0).getDecisionNote();
    }

    private boolean isWorkday(LocalDate date, Map<LocalDate, WorkCalendar> calendarMap) {
        WorkCalendar wc = calendarMap.get(date);
        if (wc != null) {
            return Boolean.TRUE.equals(wc.getIsWorkday());
        }
        DayOfWeek dow = date.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    private Shift resolveShiftForDate(Long employeeId, LocalDate date) {
        Optional<EmployeeShiftAssignment> opt = shiftAssignmentRepository.findEffectiveAssignment(employeeId, date);
        return opt.map(EmployeeShiftAssignment::getShift).orElse(null);
    }

    private LocalDateTime toUtc(LocalDateTime taipeiTime) {
        return taipeiTime.atZone(TAIPEI_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private LocalDateTime toTaipei(LocalDateTime utcTime) {
        return utcTime.atZone(ZoneOffset.UTC).withZoneSameInstant(TAIPEI_ZONE).toLocalDateTime();
    }

    private String formatHours(int minutes) {
        double hrs = minutes / 60.0;
        return String.format(Locale.US, "%.1f 小時", hrs);
    }

    private String formatHours(long minutes) {
        double hrs = minutes / 60.0;
        return String.format(Locale.US, "%.1f 小時", hrs);
    }

    private String mapStatusLabel(String status) {
        if (status == null) return "未知";
        switch (status) {
            case "DRAFT": return "草稿";
            case "PENDING": return "待主管審核";
            case "APPROVED": return "已核准";
            case "REJECTED": return "已駁回";
            case "CANCELLED": return "已撤銷";
            default: return status;
        }
    }

    private LeaveRequestDto toDto(LeaveRequest lr, String decisionNote) {
        LeaveRequestDto dto = new LeaveRequestDto();
        dto.setLeaveRequestId(lr.getLeaveRequestId());
        dto.setEmployeeId(lr.getEmployee().getEmployeeId());
        dto.setEmployeeNo(lr.getEmployee().getEmployeeNo());
        dto.setEmployeeName(lr.getEmployee().getFullName());
        dto.setLeaveTypeId(lr.getLeaveType().getLeaveTypeId());
        dto.setLeaveTypeCode(lr.getLeaveType().getLeaveTypeCode());
        dto.setLeaveTypeName(lr.getLeaveType().getLeaveTypeName());
        dto.setStartAtDisplay(toTaipei(lr.getStartAt()).format(DT_FMT));
        dto.setEndAtDisplay(toTaipei(lr.getEndAt()).format(DT_FMT));
        dto.setRequestedMinutes(lr.getRequestedMinutes());
        dto.setRequestedHoursDisplay(formatHours(lr.getRequestedMinutes()));
        dto.setReason(lr.getReason());
        dto.setStatus(lr.getStatus());
        dto.setStatusLabel(mapStatusLabel(lr.getStatus()));
        dto.setCreatedAtDisplay(toTaipei(lr.getCreatedAt()).format(DT_FMT));
        dto.setDecisionNote(decisionNote);
        return dto;
    }
}
