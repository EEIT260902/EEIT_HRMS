package com.eeit.hrms.attendance.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.eeit.hrms.attendance.dto.AttendanceRecordDto;
import com.eeit.hrms.attendance.dto.CardPunchRequest;
import com.eeit.hrms.attendance.dto.PunchRequest;
import com.eeit.hrms.attendance.dto.TodayAttendanceStatusDto;
import com.eeit.hrms.attendance.entity.AttendancePunch;
import com.eeit.hrms.attendance.entity.AttendanceRecord;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;
import com.eeit.hrms.attendance.entity.Shift;
import com.eeit.hrms.attendance.repository.AttendancePunchRepository;
import com.eeit.hrms.attendance.repository.AttendanceRecordRepository;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;

@Service
public class AttendanceService {

    public static final ZoneId TAIPEI_ZONE = ZoneId.of("Asia/Taipei");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SHIFT_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendancePunchRepository attendancePunchRepository;
    private final EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeQueryService employeeQueryService;

    public AttendanceService(
            AttendanceRecordRepository attendanceRecordRepository,
            AttendancePunchRepository attendancePunchRepository,
            EmployeeShiftAssignmentRepository shiftAssignmentRepository,
            EmployeeRepository employeeRepository,
            EmployeeQueryService employeeQueryService) {
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.attendancePunchRepository = attendancePunchRepository;
        this.shiftAssignmentRepository = shiftAssignmentRepository;
        this.employeeRepository = employeeRepository;
        this.employeeQueryService = employeeQueryService;
    }

    /**
     * [B-05] 網頁上班/下班打卡
     * 一律由後端取得登入者 employeeId 與伺服器 UTC 時間，不信任前端傳入時間或人員 ID。
     */
    @Transactional
    public AttendanceRecordDto punchWeb(Long employeeId, PunchRequest request) {
        if (employeeId == null) {
            throw new BusinessException("目前帳號未綁定員工資料，無法進行打卡");
        }

        // 鎖定員工父列，序列化同一員工同一時間的打卡請求；鎖定查詢放在 attendance Repository，
        // 不需要修改 employee 模組的 Repository。
        Employee employee = shiftAssignmentRepository.findEmployeeByIdForUpdate(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到員工資料: " + employeeId));

        ZonedDateTime nowTaipei = ZonedDateTime.now(TAIPEI_ZONE);
        LocalDate workDate = nowTaipei.toLocalDate();
        LocalDateTime nowUtc = nowTaipei.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        EmployeeShiftAssignment assignment = shiftAssignmentRepository
                .findEffectiveAssignment(employeeId, workDate)
                .orElseThrow(() -> new BusinessException("今日 (" + workDate + ") 尚未指派有效班別，請聯繫人資設定排班"));

        Shift shift = assignment.getShift();
        String punchType = request.getPunchType().trim().toUpperCase();
        // 網頁端不可自行宣稱 CARD 等其他打卡來源；此入口固定記錄為 WEB。
        String method = "WEB";

        Optional<AttendanceRecord> existingOpt = attendanceRecordRepository
                .findByEmployee_EmployeeIdAndWorkDate(employeeId, workDate);

        AttendanceRecord record;
        if ("IN".equals(punchType)) {
            if (existingOpt.isPresent() && existingOpt.get().getClockInAt() != null) {
                throw new BusinessException("今日已完成上班打卡，不可重複打上班卡");
            }
            record = existingOpt.orElseGet(AttendanceRecord::new);
            record.setEmployee(employee);
            record.setShift(shift);
            record.setWorkDate(workDate);
            record.setClockInAt(nowUtc);
            record.setClockInMethod(method);
            record.setClockInLocation(request.getPunchLocation());
            record.setStatus("OPEN");
            if (request.getRemark() != null && !request.getRemark().isBlank()) {
                record.setRemark(request.getRemark().trim());
            }
            record = attendanceRecordRepository.save(record);

        } else if ("OUT".equals(punchType)) {
            record = existingOpt.orElseThrow(() -> new BusinessException("今日尚未打上班卡，不可先打下班卡"));
            if (record.getClockInAt() == null) {
                throw new BusinessException("今日尚未打上班卡，不可先打下班卡");
            }
            if (record.getClockOutAt() != null) {
                throw new BusinessException("今日已完成下班打卡，不可重複打下班卡");
            }
            if (nowUtc.isBefore(record.getClockInAt())) {
                throw new BusinessException("下班時間不可早於上班時間");
            }

            record.setClockOutAt(nowUtc);
            record.setClockOutMethod(method);
            record.setClockOutLocation(request.getPunchLocation());
            record.setWorkedMinutes(calculateWorkedMinutes(record.getClockInAt(), nowUtc, shift));
            record.setStatus("COMPLETE");
            if (request.getRemark() != null && !request.getRemark().isBlank()) {
                String prev = record.getRemark();
                String append = request.getRemark().trim();
                record.setRemark(prev == null || prev.isBlank() ? append : prev + " | " + append);
            }
            record = attendanceRecordRepository.save(record);
        } else {
            throw new BusinessException("不支援的打卡類型: " + punchType);
        }

        // 同步寫入不可變原始打卡事件表 (attendance_punches) 留存稽核軌跡
        AttendancePunch punchEvent = new AttendancePunch();
        punchEvent.setEmployee(employee);
        punchEvent.setPunchType(punchType);
        punchEvent.setPunchedAt(nowUtc);
        punchEvent.setPunchMethod(method);
        punchEvent.setPunchLocation(request.getPunchLocation());
        punchEvent.setAttendanceRecord(record);
        attendancePunchRepository.save(punchEvent);

        return toDto(record);
    }


    /**
     * [B-04] 門禁卡機刷卡。卡號由既有 EmployeeQueryService 對應員工，不修改 employee Repository。
     * sourceEventKey 作為冪等鍵；同一裝置事件重送時不會重複彙整。
     */
    @Transactional
    public AttendanceRecordDto punchCard(CardPunchRequest request) {
        String eventKey = request.getSourceEventKey().trim();
        String cardUid = request.getCardUid().trim();
        String punchType = request.getPunchType().trim().toUpperCase();
        LocalDateTime requestedUtc = request.getPunchedAt().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
        Optional<AttendancePunch> duplicate = attendancePunchRepository.findBySourceEventKey(eventKey);
        if (duplicate.isPresent()) {
            AttendancePunch existingEvent = duplicate.get();
            boolean sameSource = existingEvent.getEmployee() != null
                    && existingEvent.getEmployee().getCardUid() != null
                    && existingEvent.getEmployee().getCardUid().equalsIgnoreCase(cardUid)
                    && punchType.equals(existingEvent.getPunchType())
                    && requestedUtc.equals(existingEvent.getPunchedAt());
            if (!sameSource) {
                throw new BusinessException("來源事件識別碼已被其他刷卡事件使用，請檢查讀卡機事件 ID");
            }
            if (existingEvent.getAttendanceRecord() == null) {
                throw new BusinessException("此門禁事件已接收，但尚無可回傳的出勤紀錄；請聯繫系統管理員");
            }
            return toDto(existingEvent.getAttendanceRecord());
        }


        var employeeSummary = employeeQueryService.findActiveByCardUid(cardUid)
                .orElseThrow(() -> new BusinessException("此門禁卡未綁定可打卡的在職員工"));
        Long employeeId = employeeSummary.employeeId();
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到門禁卡所屬員工資料"));

        if (!"IN".equals(punchType) && !"OUT".equals(punchType)) {
            throw new BusinessException("不支援的打卡類型: " + punchType);
        }
        OffsetDateTime deviceTime = request.getPunchedAt();
        LocalDate workDate = deviceTime.atZoneSameInstant(TAIPEI_ZONE).toLocalDate();
        LocalDateTime punchedAtUtc = requestedUtc;

        EmployeeShiftAssignment assignment = shiftAssignmentRepository.findEffectiveAssignment(employeeId, workDate)
                .orElseThrow(() -> new BusinessException("刷卡日期 " + workDate + " 尚未指派有效班別，無法建立出勤紀錄"));
        Shift shift = assignment.getShift();
        Optional<AttendanceRecord> existingRecord = attendanceRecordRepository
                .findByEmployee_EmployeeIdAndWorkDate(employeeId, workDate);
        AttendanceRecord record;

        if ("IN".equals(punchType)) {
            if (existingRecord.isPresent() && existingRecord.get().getClockInAt() != null) {
                throw new BusinessException("該工作日已完成上班打卡，不可重複打上班卡");
            }
            record = existingRecord.orElseGet(AttendanceRecord::new);
            record.setEmployee(employee);
            record.setShift(shift);
            record.setWorkDate(workDate);
            record.setClockInAt(punchedAtUtc);
            record.setClockInMethod("CARD");
            record.setClockInLocation(request.getPunchLocation());
            record.setStatus("OPEN");
            record = attendanceRecordRepository.save(record);
        } else {
            record = existingRecord.orElseThrow(() -> new BusinessException("尚未有上班刷卡紀錄，不可先刷下班卡"));
            if (record.getClockInAt() == null) {
                throw new BusinessException("尚未有上班刷卡紀錄，不可先刷下班卡");
            }
            if (record.getClockOutAt() != null) {
                throw new BusinessException("該工作日已完成下班打卡，不可重複打下班卡");
            }
            if (punchedAtUtc.isBefore(record.getClockInAt())) {
                throw new BusinessException("下班刷卡時間不可早於上班刷卡時間");
            }
            record.setClockOutAt(punchedAtUtc);
            record.setClockOutMethod("CARD");
            record.setClockOutLocation(request.getPunchLocation());
            record.setWorkedMinutes(calculateWorkedMinutes(record.getClockInAt(), punchedAtUtc, record.getShift()));
            record.setStatus("COMPLETE");
            record = attendanceRecordRepository.save(record);
        }

        AttendancePunch punchEvent = new AttendancePunch();
        punchEvent.setEmployee(employee);
        punchEvent.setPunchType(punchType);
        punchEvent.setPunchedAt(punchedAtUtc);
        punchEvent.setPunchMethod("CARD");
        punchEvent.setPunchLocation(request.getPunchLocation());
        punchEvent.setSourceEventKey(eventKey);
        punchEvent.setAttendanceRecord(record);
        attendancePunchRepository.save(punchEvent);
        return toDto(record);
    }

    /**
     * 取得今日打卡狀態卡片資訊
     */
    @Transactional(readOnly = true)
    public TodayAttendanceStatusDto getTodayStatus(Long employeeId) {
        ZonedDateTime nowTaipei = ZonedDateTime.now(TAIPEI_ZONE);
        LocalDate today = nowTaipei.toLocalDate();

        TodayAttendanceStatusDto dto = new TodayAttendanceStatusDto();
        dto.setWorkDate(today);
        dto.setServerTimeTaipei(nowTaipei.format(DATETIME_FMT));

        shiftAssignmentRepository.findEffectiveAssignment(employeeId, today).ifPresent(a -> {
            Shift s = a.getShift();
            dto.setHasAssignedShift(true);
            dto.setShiftName(s.getShiftName());
            dto.setShiftTimeRange(s.getStartTime().format(SHIFT_TIME_FMT) + " - " + s.getEndTime().format(SHIFT_TIME_FMT));
        });

        Optional<AttendanceRecord> recordOpt = attendanceRecordRepository
                .findByEmployee_EmployeeIdAndWorkDate(employeeId, today);

        if (recordOpt.isPresent()) {
            AttendanceRecord r = recordOpt.get();
            dto.setHasClockedIn(r.getClockInAt() != null);
            dto.setHasClockedOut(r.getClockOutAt() != null);
            dto.setClockInTime(formatUtcToTaipeiTime(r.getClockInAt()));
            dto.setClockOutTime(formatUtcToTaipeiTime(r.getClockOutAt()));
            dto.setWorkedHoursDisplay(formatMinutesToHours(r.getWorkedMinutes()));
            dto.setStatus(r.getStatus());
            dto.setStatusLabel(toStatusLabel(r.getStatus()));
        } else {
            dto.setHasClockedIn(false);
            dto.setHasClockedOut(false);
            dto.setStatus("NOT_CLOCKED");
            dto.setStatusLabel("尚未打卡");
        }
        return dto;
    }

    /**
     * [B-06] 查詢個人出勤紀錄（依年月或日期區間）
     */
    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> getPersonalRecords(Long employeeId, YearMonth yearMonth) {
        YearMonth targetYm = (yearMonth != null) ? yearMonth : YearMonth.now(TAIPEI_ZONE);
        LocalDate startDate = targetYm.atDay(1);
        LocalDate endDate = targetYm.atEndOfMonth();

        return attendanceRecordRepository
                .findByEmployeeAndDateRange(employeeId, startDate, endDate)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> getPersonalRecords(Long employeeId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BusinessException("查詢起訖日期不正確");
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) > 366) {
            throw new BusinessException("單次出勤查詢區間不可超過 367 天");
        }
        return attendanceRecordRepository.findByEmployeeAndDateRange(employeeId, startDate, endDate)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    /**
     * 計算實際工作分鐘數（扣除固定休息時間，不低於 0）
     */
    private int calculateWorkedMinutes(LocalDateTime clockInUtc, LocalDateTime clockOutUtc, Shift shift) {
        long totalMinutes = Duration.between(clockInUtc, clockOutUtc).toMinutes();
        int breakMinutes = (shift != null && shift.getBreakMinutes() != null) ? shift.getBreakMinutes() : 0;
        // 若總停留時間大於休息時間才扣除休息分鐘，避免短暫測試打卡變負數
        long netMinutes = totalMinutes > breakMinutes ? (totalMinutes - breakMinutes) : totalMinutes;
        return (int) Math.max(0, netMinutes);
    }

    public AttendanceRecordDto toDto(AttendanceRecord r) {
        AttendanceRecordDto dto = new AttendanceRecordDto();
        dto.setAttendanceId(r.getAttendanceId());
        if (r.getEmployee() != null) {
            dto.setEmployeeId(r.getEmployee().getEmployeeId());
            dto.setEmployeeNo(r.getEmployee().getEmployeeNo());
            dto.setEmployeeName(r.getEmployee().getFullName());
        }
        if (r.getShift() != null) {
            dto.setShiftId(r.getShift().getShiftId());
            dto.setShiftCode(r.getShift().getShiftCode());
            dto.setShiftName(r.getShift().getShiftName());
            dto.setShiftTimeRange(r.getShift().getStartTime().format(SHIFT_TIME_FMT)
                    + " - " + r.getShift().getEndTime().format(SHIFT_TIME_FMT));
        }
        dto.setWorkDate(r.getWorkDate());
        dto.setClockInTime(formatUtcToTaipeiTime(r.getClockInAt()));
        dto.setClockOutTime(formatUtcToTaipeiTime(r.getClockOutAt()));
        dto.setClockInMethod(r.getClockInMethod());
        dto.setClockOutMethod(r.getClockOutMethod());
        dto.setClockInLocation(r.getClockInLocation());
        dto.setClockOutLocation(r.getClockOutLocation());
        dto.setWorkedMinutes(r.getWorkedMinutes());
        dto.setWorkedHoursDisplay(formatMinutesToHours(r.getWorkedMinutes()));
        dto.setStatus(r.getStatus());
        dto.setStatusLabel(toStatusLabel(r.getStatus()));
        dto.setRemark(r.getRemark());
        return dto;
    }

    private String formatUtcToTaipeiTime(LocalDateTime utcTime) {
        if (utcTime == null) return null;
        return utcTime.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(TAIPEI_ZONE)
                .format(TIME_FMT);
    }

    private String formatMinutesToHours(Integer minutes) {
        if (minutes == null) return "-";
        int h = minutes / 60;
        int m = minutes % 60;
        return String.format("%d 小時 %02d 分", h, m);
    }

    private String toStatusLabel(String status) {
        if (status == null) return "未知";
        return switch (status) {
            case "OPEN" -> "已上班（未下班）";
            case "COMPLETE" -> "正常出勤";
            case "ABSENT" -> "缺勤";
            case "CORRECTED" -> "已更正";
            default -> status;
        };
    }
}
