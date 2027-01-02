package com.eeit.hrms.attendance.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ShiftAssignmentRequest {
    @NotNull @Positive private Long employeeId;
    @NotNull @Positive private Long shiftId;
    @NotNull private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long v) { employeeId = v; }
    public Long getShiftId() { return shiftId; }
    public void setShiftId(Long v) { shiftId = v; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate v) { effectiveFrom = v; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate v) { effectiveTo = v; }
}
