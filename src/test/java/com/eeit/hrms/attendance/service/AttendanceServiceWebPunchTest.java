package com.eeit.hrms.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eeit.hrms.attendance.dto.PunchRequest;
import com.eeit.hrms.attendance.entity.AttendanceRecord;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;
import com.eeit.hrms.attendance.entity.Shift;
import com.eeit.hrms.attendance.repository.AttendancePunchRepository;
import com.eeit.hrms.attendance.repository.AttendanceRecordRepository;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceWebPunchTest {
    @Mock AttendanceRecordRepository attendanceRecordRepository;
    @Mock AttendancePunchRepository attendancePunchRepository;
    @Mock EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock EmployeeQueryService employeeQueryService;

    private AttendanceService service;
    private Employee employee;
    private Shift shift;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        service = new AttendanceService(attendanceRecordRepository, attendancePunchRepository,
                shiftAssignmentRepository, employeeRepository, employeeQueryService);
        today = LocalDate.now(ZoneId.of("Asia/Taipei"));
        employee = new Employee();
        employee.setEmployeeId(71L);
        employee.setEmployeeNo("QA-071");
        employee.setFullName("網頁打卡測試員");
        shift = new Shift();
        shift.setShiftId(9L);
        shift.setShiftCode("QA-DAY");
        shift.setShiftName("測試日班");
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(LocalTime.of(18, 0));
        shift.setBreakMinutes(60);
    }

    @Test
    void webClockInUsesAuthenticatedEmployeeAndServerMethod() {
        when(shiftAssignmentRepository.findEmployeeByIdForUpdate(71L)).thenReturn(Optional.of(employee));
        when(shiftAssignmentRepository.findEffectiveAssignment(71L, today))
                .thenReturn(Optional.of(assignment()));
        when(attendanceRecordRepository.findByEmployee_EmployeeIdAndWorkDate(71L, today))
                .thenReturn(Optional.empty());
        when(attendanceRecordRepository.save(any(AttendanceRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PunchRequest request = request("IN");
        request.setPunchMethod("CARD"); // 網頁端不得偽裝其他來源
        var result = service.punchWeb(71L, request);

        assertEquals("OPEN", result.getStatus());
        assertEquals("WEB", result.getClockInMethod());
        assertEquals(today, result.getWorkDate());
        verify(shiftAssignmentRepository).findEmployeeByIdForUpdate(71L);
        verify(attendancePunchRepository).save(any());
        verify(employeeRepository, never()).findById(any());
    }

    @Test
    void rejectsWebPunchWhenNoEffectiveShiftIsAssigned() {
        when(shiftAssignmentRepository.findEmployeeByIdForUpdate(71L)).thenReturn(Optional.of(employee));
        when(shiftAssignmentRepository.findEffectiveAssignment(71L, today)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.punchWeb(71L, request("IN")));
        verify(attendanceRecordRepository, never()).save(any());
        verify(attendancePunchRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateWebClockIn() {
        AttendanceRecord existing = new AttendanceRecord();
        existing.setEmployee(employee);
        existing.setShift(shift);
        existing.setWorkDate(today);
        existing.setClockInAt(LocalDateTime.now(ZoneOffset.UTC));
        existing.setStatus("OPEN");
        when(shiftAssignmentRepository.findEmployeeByIdForUpdate(71L)).thenReturn(Optional.of(employee));
        when(shiftAssignmentRepository.findEffectiveAssignment(71L, today))
                .thenReturn(Optional.of(assignment()));
        when(attendanceRecordRepository.findByEmployee_EmployeeIdAndWorkDate(71L, today))
                .thenReturn(Optional.of(existing));

        assertThrows(BusinessException.class, () -> service.punchWeb(71L, request("IN")));
        verify(attendanceRecordRepository, never()).save(any());
        verify(attendancePunchRepository, never()).save(any());
    }

    @Test
    void webClockOutCompletesAttendanceAndCalculatesNetMinutes() {
        AttendanceRecord existing = new AttendanceRecord();
        existing.setEmployee(employee);
        existing.setShift(shift);
        existing.setWorkDate(today);
        existing.setClockInAt(LocalDateTime.now(ZoneOffset.UTC).minusHours(9));
        existing.setClockInMethod("WEB");
        existing.setStatus("OPEN");
        when(shiftAssignmentRepository.findEmployeeByIdForUpdate(71L)).thenReturn(Optional.of(employee));
        when(shiftAssignmentRepository.findEffectiveAssignment(71L, today))
                .thenReturn(Optional.of(assignment()));
        when(attendanceRecordRepository.findByEmployee_EmployeeIdAndWorkDate(71L, today))
                .thenReturn(Optional.of(existing));
        when(attendanceRecordRepository.save(any(AttendanceRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.punchWeb(71L, request("OUT"));

        assertEquals("COMPLETE", result.getStatus());
        assertEquals("WEB", result.getClockOutMethod());
        assertNotNull(result.getClockOutTime());
        assertTrue(result.getWorkedMinutes() >= 470 && result.getWorkedMinutes() <= 480);
        verify(attendancePunchRepository).save(any());
    }

    @Test
    void rejectsWebClockOutBeforeClockIn() {
        when(shiftAssignmentRepository.findEmployeeByIdForUpdate(71L)).thenReturn(Optional.of(employee));
        when(shiftAssignmentRepository.findEffectiveAssignment(71L, today))
                .thenReturn(Optional.of(assignment()));
        when(attendanceRecordRepository.findByEmployee_EmployeeIdAndWorkDate(71L, today))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.punchWeb(71L, request("OUT")));
        verify(attendanceRecordRepository, never()).save(any());
        verify(attendancePunchRepository, never()).save(any());
    }

    private EmployeeShiftAssignment assignment() {
        EmployeeShiftAssignment assignment = new EmployeeShiftAssignment();
        assignment.setEmployee(employee);
        assignment.setShift(shift);
        assignment.setEffectiveFrom(today.minusDays(5));
        return assignment;
    }

    private PunchRequest request(String type) {
        PunchRequest request = new PunchRequest();
        request.setPunchType(type);
        request.setPunchMethod("WEB");
        request.setPunchLocation("測試辦公室");
        return request;
    }
}
