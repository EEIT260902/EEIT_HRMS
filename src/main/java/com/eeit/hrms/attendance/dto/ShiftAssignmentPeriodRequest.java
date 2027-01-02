package com.eeit.hrms.attendance.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;

public class ShiftAssignmentPeriodRequest {
    @NotNull(message = "請設定生效起日")
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;

    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public LocalDate getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(LocalDate effectiveTo) { this.effectiveTo = effectiveTo; }
}
