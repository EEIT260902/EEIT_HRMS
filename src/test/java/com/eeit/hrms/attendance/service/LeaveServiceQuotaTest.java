package com.eeit.hrms.attendance.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.eeit.hrms.attendance.dto.LeaveApplyRequest;
import com.eeit.hrms.attendance.entity.*;
import com.eeit.hrms.attendance.repository.*;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
class LeaveServiceQuotaTest {
 @Mock LeaveTypeRepository types; @Mock LeaveBalanceRepository balances; @Mock LeaveRequestRepository requests;
 @Mock LeaveApprovalRepository approvals; @Mock EmployeeRepository employees; @Mock EmployeeShiftAssignmentRepository assignments;
 @Mock WorkCalendarRepository calendars; @Mock OvertimeRequestRepository overtime;
 LeaveService service; Employee employee; LeaveType type; LeaveBalance balance; LocalDate day;
 @BeforeEach void setup(){service=new LeaveService(types,balances,requests,approvals,employees,assignments,calendars,overtime);day=LocalDate.now(LeaveService.TAIPEI_ZONE).plusDays(1);while(day.getDayOfWeek().getValue()>5)day=day.plusDays(1);employee=new Employee();employee.setEmployeeId(88L);type=new LeaveType();type.setLeaveTypeId(3L);type.setLeaveTypeName("特休");type.setLeaveTypeCode("ANNUAL");type.setIsActive(true);type.setRequiresBalance(true);type.setPaidRatio(BigDecimal.ONE);balance=new LeaveBalance();balance.setAllocatedMinutes(240);balance.setUsedMinutes(0);}
 @Test void pendingLeaveReservationsReduceAvailableBalance(){
  Shift shift=new Shift();shift.setStartTime(LocalTime.of(9,0));shift.setEndTime(LocalTime.of(18,0));shift.setBreakMinutes(60);
  EmployeeShiftAssignment a=new EmployeeShiftAssignment();a.setShift(shift);
  when(assignments.findEmployeeByIdForUpdate(88L)).thenReturn(Optional.of(employee));when(types.findById(3L)).thenReturn(Optional.of(type));
  when(calendars.findByWorkDateBetween(day,day)).thenReturn(java.util.List.of());when(assignments.findEffectiveAssignment(88L,day)).thenReturn(Optional.of(a));
  when(requests.existsOverlappingLeave(eq(88L),any(),any(),anyCollection(),isNull())).thenReturn(false);
  when(overtime.existsOverlappingOvertime(eq(88L),any(),any(),anyCollection(),isNull())).thenReturn(false);
  when(balances.findForUpdate(88L,3L,(short)day.getYear())).thenReturn(Optional.of(balance));when(requests.sumPendingMinutes(eq(88L),eq(3L),any(),any())).thenReturn(180L);
  LeaveApplyRequest req=new LeaveApplyRequest();req.setLeaveTypeId(3L);req.setStartAt(LocalDateTime.of(day,LocalTime.of(9,0)));req.setEndAt(LocalDateTime.of(day,LocalTime.of(11,0)));req.setReason("test");
  assertThrows(BusinessException.class,()->service.applyLeave(88L,req));verify(requests,never()).save(any());
 }
}
