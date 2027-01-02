package com.eeit.hrms.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eeit.hrms.attendance.entity.AttendancePunch;
import com.eeit.hrms.attendance.entity.AttendanceRecord;
import com.eeit.hrms.attendance.repository.AttendancePunchRepository;
import com.eeit.hrms.attendance.repository.AttendanceRecordRepository;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.service.EmployeeQueryService;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceCardPunchTest {
    @Mock AttendanceRecordRepository attendanceRecordRepository;
    @Mock AttendancePunchRepository attendancePunchRepository;
    @Mock EmployeeShiftAssignmentRepository shiftAssignmentRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock EmployeeQueryService employeeQueryService;

    private AttendanceService service;

    @BeforeEach
    void setUp() {
        service = new AttendanceService(attendanceRecordRepository, attendancePunchRepository,
                shiftAssignmentRepository, employeeRepository, employeeQueryService);
    }

    @Test
    void rejectsUnboundCardWithoutWritingAttendance() {
        var request = request("UNKNOWN-CARD", "EVT-001");
        when(attendancePunchRepository.findBySourceEventKey("EVT-001")).thenReturn(Optional.empty());
        when(employeeQueryService.findActiveByCardUid("UNKNOWN-CARD")).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.punchCard(request));
        verify(attendancePunchRepository, never()).save(any());
        verify(attendanceRecordRepository, never()).save(any());
    }

    @Test
    void repeatedSourceEventReturnsOriginalAttendanceWithoutWritingAgain() {
        AttendanceRecord record = new AttendanceRecord();
        record.setAttendanceId(42L);
        record.setWorkDate(LocalDate.of(2027, 1, 2));
        record.setStatus("OPEN");
        Employee employee = new Employee();
        employee.setCardUid("CARD-001");
        AttendancePunch event = new AttendancePunch();
        event.setSourceEventKey("EVT-RETRY");
        event.setPunchType("IN");
        event.setPunchedAt(java.time.LocalDateTime.of(2027, 1, 2, 1, 0));
        event.setEmployee(employee);
        event.setAttendanceRecord(record);
        when(attendancePunchRepository.findBySourceEventKey("EVT-RETRY")).thenReturn(Optional.of(event));

        var result = service.punchCard(request("CARD-001", "EVT-RETRY"));

        assertEquals(42L, result.getAttendanceId());
        verify(employeeQueryService, never()).findActiveByCardUid(anyString());
        verify(attendancePunchRepository, never()).save(any());
        verify(attendanceRecordRepository, never()).save(any());
    }

    private com.eeit.hrms.attendance.dto.CardPunchRequest request(String card, String key) {
        var request = new com.eeit.hrms.attendance.dto.CardPunchRequest();
        request.setCardUid(card);
        request.setPunchType("IN");
        request.setSourceEventKey(key);
        request.setPunchedAt(java.time.OffsetDateTime.parse("2027-01-02T09:00:00+08:00"));
        request.setPunchLocation("總公司大門");
        return request;
    }
}
