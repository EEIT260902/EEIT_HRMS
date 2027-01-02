package com.eeit.hrms.attendance.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalTime;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.eeit.hrms.attendance.dto.ShiftSaveRequest;
import com.eeit.hrms.attendance.dto.ShiftAssignmentRequest;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.attendance.entity.EmployeeShiftAssignment;
import com.eeit.hrms.attendance.entity.Shift;
import com.eeit.hrms.attendance.repository.EmployeeShiftAssignmentRepository;
import com.eeit.hrms.attendance.repository.ShiftRepository;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
class ShiftManagementServiceTest {
    @Mock private ShiftRepository shiftRepository;
    @Mock private EmployeeShiftAssignmentRepository assignmentRepository;
    @Mock private EmployeeRepository employeeRepository;
    private ShiftManagementService service;

    @BeforeEach
    void setUp() {
        service = new ShiftManagementService(shiftRepository, assignmentRepository, employeeRepository);
    }

    @Test
    void createsValidDayShift() {
        ShiftSaveRequest request = request("DAY-A", LocalTime.of(9, 0), LocalTime.of(18, 0), 60);
        when(shiftRepository.existsByShiftCode("DAY-A")).thenReturn(false);
        when(shiftRepository.save(any(Shift.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.createShift(request);

        assertEquals("DAY-A", result.shiftCode());
        assertEquals("一般日班", result.shiftName());
        assertEquals(60, result.breakMinutes());
    }

    @Test
    void rejectsOvernightOrInvalidShiftTime() {
        ShiftSaveRequest request = request("NIGHT-A", LocalTime.of(18, 0), LocalTime.of(9, 0), 60);
        when(shiftRepository.existsByShiftCode("NIGHT-A")).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class, () -> service.createShift(request));

        assertEquals("目前僅支援固定日班，下班時間必須晚於上班時間", error.getMessage());
        verify(shiftRepository, never()).save(any());
    }

    @Test
    void rejectsBreakLongerThanShift() {
        ShiftSaveRequest request = request("DAY-B", LocalTime.of(9, 0), LocalTime.of(18, 0), 540);
        when(shiftRepository.existsByShiftCode("DAY-B")).thenReturn(false);
        assertThrows(BusinessException.class, () -> service.createShift(request));
        verify(shiftRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateShiftCode() {
        ShiftSaveRequest request = request("DAY-A", LocalTime.of(9, 0), LocalTime.of(18, 0), 60);
        when(shiftRepository.existsByShiftCode("DAY-A")).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.createShift(request));
        verify(shiftRepository, never()).save(any());
    }

    @Test
    void rejectsAssignmentWithEmptyOrReversedPeriodBeforeDatabaseWrite() {
        ShiftAssignmentRequest request = new ShiftAssignmentRequest();
        request.setEmployeeId(7L);
        request.setShiftId(2L);
        request.setEffectiveFrom(LocalDate.of(2027, 2, 1));
        request.setEffectiveTo(LocalDate.of(2027, 2, 1));
        assertThrows(BusinessException.class, () -> service.createAssignment(request));
        verify(assignmentRepository, never()).findEmployeeByIdForUpdate(any());
        verify(assignmentRepository, never()).save(any(EmployeeShiftAssignment.class));
    }

    @Test
    void rejectsOverlappingEmployeeAssignment() {
        Employee employee = new Employee();
        employee.setEmployeeId(7L);
        employee.setEmploymentStatus("ACTIVE");
        Shift shift = new Shift();
        shift.setShiftId(2L);
        shift.setIsActive(true);
        ShiftAssignmentRequest request = new ShiftAssignmentRequest();
        request.setEmployeeId(7L);
        request.setShiftId(2L);
        request.setEffectiveFrom(LocalDate.of(2027, 2, 1));
        request.setEffectiveTo(LocalDate.of(2027, 3, 1));
        when(assignmentRepository.findEmployeeByIdForUpdate(7L)).thenReturn(Optional.of(employee));
        when(shiftRepository.findById(2L)).thenReturn(Optional.of(shift));
        when(assignmentRepository.existsOverlappingAssignment(7L, request.getEffectiveFrom(), request.getEffectiveTo(), null)).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.createAssignment(request));
        verify(assignmentRepository, never()).save(any(EmployeeShiftAssignment.class));
    }

    @Test
    void updatesAssignmentPeriodWhenNoOverlap() {
        Employee employee = new Employee();
        employee.setEmployeeId(7L);
        Department department = new Department();
        department.setDepartmentName("資訊部");
        employee.setDepartment(department);
        Shift shift = new Shift();
        shift.setShiftId(2L);
        shift.setShiftCode("DAY-A");
        shift.setShiftName("日班");
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(LocalTime.of(18, 0));
        EmployeeShiftAssignment assignment = new EmployeeShiftAssignment();
        assignment.setShiftAssignmentId(99L);
        assignment.setEmployee(employee);
        assignment.setShift(shift);
        assignment.setEffectiveFrom(LocalDate.of(2027, 2, 1));
        when(assignmentRepository.findById(99L)).thenReturn(Optional.of(assignment));
        when(assignmentRepository.findEmployeeByIdForUpdate(7L)).thenReturn(Optional.of(employee));
        when(assignmentRepository.existsOverlappingAssignment(7L, LocalDate.of(2027, 2, 5),
                LocalDate.of(2027, 3, 1), 99L)).thenReturn(false);
        when(assignmentRepository.save(assignment)).thenReturn(assignment);

        var result = service.updateAssignmentPeriod(99L, LocalDate.of(2027, 2, 5), LocalDate.of(2027, 3, 1));

        assertEquals(LocalDate.of(2027, 2, 5), result.effectiveFrom());
        assertEquals(LocalDate.of(2027, 3, 1), result.effectiveTo());
    }

    @Test
    void rejectsOverlappingUpdatedAssignmentPeriod() {
        Employee employee = new Employee();
        employee.setEmployeeId(7L);
        EmployeeShiftAssignment assignment = new EmployeeShiftAssignment();
        assignment.setShiftAssignmentId(99L);
        assignment.setEmployee(employee);
        assignment.setEffectiveFrom(LocalDate.of(2027, 2, 1));
        when(assignmentRepository.findById(99L)).thenReturn(Optional.of(assignment));
        when(assignmentRepository.findEmployeeByIdForUpdate(7L)).thenReturn(Optional.of(employee));
        when(assignmentRepository.existsOverlappingAssignment(7L, LocalDate.of(2027, 2, 5),
                LocalDate.of(2027, 3, 1), 99L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.updateAssignmentPeriod(
                99L, LocalDate.of(2027, 2, 5), LocalDate.of(2027, 3, 1)));
        verify(assignmentRepository, never()).save(any(EmployeeShiftAssignment.class));
    }

    private ShiftSaveRequest request(String code, LocalTime start, LocalTime end, int breakMinutes) {
        ShiftSaveRequest request = new ShiftSaveRequest();
        request.setShiftCode(code);
        request.setShiftName("一般日班");
        request.setStartTime(start);
        request.setEndTime(end);
        request.setBreakMinutes(breakMinutes);
        request.setLateGraceMinutes(5);
        request.setEarlyLeaveGraceMinutes(5);
        return request;
    }
}
