package com.eeit.hrms.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.eeit.hrms.attendance.dto.OvertimeApplyRequest;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.attendance.repository.LeaveRequestRepository;
import com.eeit.hrms.attendance.repository.OvertimeRequestRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
class OvertimeServiceTest {
 @Mock OvertimeRequestRepository overtime; @Mock EmployeeShiftAssignmentRepository locks; @Mock EmployeeRepository employees; @Mock LeaveRequestRepository leaves;
 OvertimeService service; Employee employee;
 @BeforeEach void setup(){service=new OvertimeService(overtime,locks,employees,leaves);employee=new Employee();employee.setEmployeeId(77L);}
 @Test void blocksMonthlyOvertimeAboveFortySixHours(){
  when(locks.findEmployeeByIdForUpdate(77L)).thenReturn(Optional.of(employee));when(overtime.existsOverlappingOvertime(eq(77L),any(),any(),anyCollection(),isNull())).thenReturn(false);when(leaves.existsOverlappingLeave(eq(77L),any(),any(),anyCollection(),isNull())).thenReturn(false);when(overtime.sumCommittedMinutesInMonth(eq(77L),any(),any())).thenReturn(2700L);
  OvertimeApplyRequest req=new OvertimeApplyRequest();req.setStartAt(LocalDateTime.of(2026,12,10,18,0));req.setEndAt(LocalDateTime.of(2026,12,10,20,0));req.setOvertimeType("WEEKDAY");req.setReason("release support");
  assertThrows(BusinessException.class,()->service.submit(77L,req));verify(overtime,never()).save(any());
 }
 @Test void rejectsOvertimeCrossingCalendarMonth(){
  when(locks.findEmployeeByIdForUpdate(77L)).thenReturn(Optional.of(employee));
  OvertimeApplyRequest req=new OvertimeApplyRequest();req.setStartAt(LocalDateTime.of(2026,12,31,23,0));req.setEndAt(LocalDateTime.of(2027,1,1,1,0));req.setOvertimeType("WEEKDAY");req.setReason("x");
  assertThrows(BusinessException.class,()->service.submit(77L,req));verify(overtime,never()).save(any());
 }
}
