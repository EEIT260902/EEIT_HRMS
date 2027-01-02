package com.eeit.hrms.attendance.service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eeit.hrms.attendance.dto.EmployeeOptionDto;
import com.eeit.hrms.attendance.dto.ShiftAssignmentDto;
import com.eeit.hrms.attendance.dto.ShiftAssignmentRequest;
import com.eeit.hrms.attendance.dto.ShiftDto;
import com.eeit.hrms.attendance.dto.ShiftSaveRequest;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;
import com.eeit.hrms.attendance.entity.Shift;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.attendance.repository.ShiftRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@Service
public class ShiftManagementService {
    private final ShiftRepository shiftRepository;
    private final EmployeeShiftAssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;

    public ShiftManagementService(ShiftRepository shiftRepository,
            EmployeeShiftAssignmentRepository assignmentRepository,
            EmployeeRepository employeeRepository) {
        this.shiftRepository = shiftRepository;
        this.assignmentRepository = assignmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<ShiftDto> getShifts() {
        return shiftRepository.findAll().stream()
                .sorted((a,b) -> a.getShiftCode().compareToIgnoreCase(b.getShiftCode()))
                .map(this::toShiftDto).toList();
    }

    @Transactional
    public ShiftDto createShift(ShiftSaveRequest request) {
        String code = request.getShiftCode().trim().toUpperCase(Locale.ROOT);
        if (shiftRepository.existsByShiftCode(code)) throw new BusinessException("班別代碼已存在");
        validateShift(request);
        Shift shift = new Shift();
        shift.setShiftCode(code);
        shift.setShiftName(request.getShiftName().trim());
        shift.setStartTime(request.getStartTime());
        shift.setEndTime(request.getEndTime());
        shift.setBreakMinutes(request.getBreakMinutes());
        shift.setLateGraceMinutes(request.getLateGraceMinutes());
        shift.setEarlyLeaveGraceMinutes(request.getEarlyLeaveGraceMinutes());
        shift.setIsActive(true);
        return toShiftDto(shiftRepository.save(shift));
    }

    /** Used shift definitions are immutable; create a new code/version instead of rewriting historical attendance. */
    @Transactional
    public ShiftDto setShiftActive(Long id, boolean active) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("找不到班別 ID: " + id));
        shift.setIsActive(active);
        return toShiftDto(shiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<EmployeeOptionDto> getEmployees() {
        return employeeRepository.findAllActiveWithDetails().stream()
                .map(e -> new EmployeeOptionDto(e.getEmployeeId(), e.getEmployeeNo(), e.getFullName(),
                        e.getDepartment().getDepartmentName(), e.getPosition().getPositionName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ShiftAssignmentDto> getAssignments() {
        return assignmentRepository.findAllWithDetails().stream().map(this::toAssignmentDto).toList();
    }

    @Transactional
    public ShiftAssignmentDto createAssignment(ShiftAssignmentRequest request) {
        validatePeriod(request.getEffectiveFrom(), request.getEffectiveTo());
        // Serialize all assignment writes for the same employee before checking the half-open date range.
        Employee employee = assignmentRepository.findEmployeeByIdForUpdate(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("找不到員工 ID: " + request.getEmployeeId()));
        if ("TERMINATED".equals(employee.getEmploymentStatus()) || "RETIRED".equals(employee.getEmploymentStatus())) {
            throw new BusinessException("離職或退休員工不可新增班別指派");
        }
        Shift shift = shiftRepository.findById(request.getShiftId())
                .orElseThrow(() -> new ResourceNotFoundException("找不到班別 ID: " + request.getShiftId()));
        if (!Boolean.TRUE.equals(shift.getIsActive())) throw new BusinessException("停用中的班別不可指派");
        if (assignmentRepository.existsOverlappingAssignment(request.getEmployeeId(),
                request.getEffectiveFrom(), request.getEffectiveTo(), null)) {
            throw new BusinessException("員工在此生效期間已有班別指派，期間不可重疊");
        }
        EmployeeShiftAssignment assignment = new EmployeeShiftAssignment();
        assignment.setEmployee(employee);
        assignment.setShift(shift);
        assignment.setEffectiveFrom(request.getEffectiveFrom());
        assignment.setEffectiveTo(request.getEffectiveTo());
        return toAssignmentDto(assignmentRepository.save(assignment));
    }

    @Transactional
    public ShiftAssignmentDto updateAssignmentEndDate(Long assignmentId, LocalDate effectiveTo) {
        EmployeeShiftAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到班別指派 ID: " + assignmentId));
        assignmentRepository.findEmployeeByIdForUpdate(assignment.getEmployee().getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("找不到員工資料"));
        validatePeriod(assignment.getEffectiveFrom(), effectiveTo);
        if (assignmentRepository.existsOverlappingAssignment(assignment.getEmployee().getEmployeeId(),
                assignment.getEffectiveFrom(), effectiveTo, assignmentId)) {
            throw new BusinessException("調整後的生效期間與其他班別指派重疊");
        }
        assignment.setEffectiveTo(effectiveTo);
        return toAssignmentDto(assignmentRepository.save(assignment));
    }

    @Transactional
    public ShiftAssignmentDto updateAssignmentPeriod(Long assignmentId, LocalDate effectiveFrom, LocalDate effectiveTo) {
        EmployeeShiftAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到班別指派 ID: " + assignmentId));
        Long employeeId = assignment.getEmployee().getEmployeeId();
        assignmentRepository.findEmployeeByIdForUpdate(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到員工資料"));
        validatePeriod(effectiveFrom, effectiveTo);
        if (assignmentRepository.existsOverlappingAssignment(employeeId, effectiveFrom, effectiveTo, assignmentId)) {
            throw new BusinessException("調整後的生效期間與其他班別指派重疊");
        }
        assignment.setEffectiveFrom(effectiveFrom);
        assignment.setEffectiveTo(effectiveTo);
        return toAssignmentDto(assignmentRepository.save(assignment));
    }

    private void validateShift(ShiftSaveRequest r) {
        if (r.getShiftName() == null || r.getShiftName().isBlank()) throw new BusinessException("請輸入班別名稱");
        if (!r.getEndTime().isAfter(r.getStartTime())) throw new BusinessException("目前僅支援固定日班，下班時間必須晚於上班時間");
        long duration = Duration.between(r.getStartTime(), r.getEndTime()).toMinutes();
        if (r.getBreakMinutes() < 0 || r.getBreakMinutes() >= duration) throw new BusinessException("休息分鐘必須大於等於 0 且小於班別總長");
        if (r.getLateGraceMinutes() < 0 || r.getEarlyLeaveGraceMinutes() < 0) throw new BusinessException("寬限分鐘不可為負數");
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null) throw new BusinessException("請設定生效起日");
        if (to != null && !to.isAfter(from)) throw new BusinessException("生效迄日為不包含當日的日期，必須晚於生效起日");
    }

    private ShiftDto toShiftDto(Shift s) {
        return new ShiftDto(s.getShiftId(), s.getShiftCode(), s.getShiftName(), s.getStartTime(), s.getEndTime(),
                s.getBreakMinutes(), s.getLateGraceMinutes(), s.getEarlyLeaveGraceMinutes(), s.getIsActive());
    }

    private ShiftAssignmentDto toAssignmentDto(EmployeeShiftAssignment a) {
        Employee e = a.getEmployee();
        return new ShiftAssignmentDto(a.getShiftAssignmentId(), e.getEmployeeId(), e.getEmployeeNo(), e.getFullName(),
                e.getDepartment().getDepartmentName(), a.getShift().getShiftId(), a.getShift().getShiftCode(),
                a.getShift().getShiftName(), a.getEffectiveFrom(), a.getEffectiveTo());
    }
}
