package com.eeit.hrms.attendance.dto;

import java.time.LocalTime;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ShiftSaveRequest {
    @NotBlank @Size(max = 30)
    private String shiftCode;
    @NotBlank @Size(max = 100)
    private String shiftName;
    @NotNull private LocalTime startTime;
    @NotNull private LocalTime endTime;
    @NotNull @Min(0) @Max(1439) private Integer breakMinutes = 0;
    @NotNull @Min(0) @Max(1440) private Integer lateGraceMinutes = 0;
    @NotNull @Min(0) @Max(1440) private Integer earlyLeaveGraceMinutes = 0;
    public String getShiftCode() { return shiftCode; }
    public void setShiftCode(String v) { shiftCode = v; }
    public String getShiftName() { return shiftName; }
    public void setShiftName(String v) { shiftName = v; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime v) { startTime = v; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime v) { endTime = v; }
    public Integer getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(Integer v) { breakMinutes = v; }
    public Integer getLateGraceMinutes() { return lateGraceMinutes; }
    public void setLateGraceMinutes(Integer v) { lateGraceMinutes = v; }
    public Integer getEarlyLeaveGraceMinutes() { return earlyLeaveGraceMinutes; }
    public void setEarlyLeaveGraceMinutes(Integer v) { earlyLeaveGraceMinutes = v; }
}
