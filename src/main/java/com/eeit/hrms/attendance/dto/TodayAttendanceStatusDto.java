package com.eeit.hrms.attendance.dto;

import java.time.LocalDate;

public class TodayAttendanceStatusDto {

    private LocalDate workDate;
    private String serverTimeTaipei;
    private String shiftName;
    private String shiftTimeRange;
    private boolean hasAssignedShift;
    private boolean hasClockedIn;
    private boolean hasClockedOut;
    private String clockInTime;
    private String clockOutTime;
    private String workedHoursDisplay;
    private String status;
    private String statusLabel;

    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public String getServerTimeTaipei() { return serverTimeTaipei; }
    public void setServerTimeTaipei(String serverTimeTaipei) { this.serverTimeTaipei = serverTimeTaipei; }
    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }
    public String getShiftTimeRange() { return shiftTimeRange; }
    public void setShiftTimeRange(String shiftTimeRange) { this.shiftTimeRange = shiftTimeRange; }
    public boolean isHasAssignedShift() { return hasAssignedShift; }
    public void setHasAssignedShift(boolean hasAssignedShift) { this.hasAssignedShift = hasAssignedShift; }
    public boolean isHasClockedIn() { return hasClockedIn; }
    public void setHasClockedIn(boolean hasClockedIn) { this.hasClockedIn = hasClockedIn; }
    public boolean isHasClockedOut() { return hasClockedOut; }
    public void setHasClockedOut(boolean hasClockedOut) { this.hasClockedOut = hasClockedOut; }
    public String getClockInTime() { return clockInTime; }
    public void setClockInTime(String clockInTime) { this.clockInTime = clockInTime; }
    public String getClockOutTime() { return clockOutTime; }
    public void setClockOutTime(String clockOutTime) { this.clockOutTime = clockOutTime; }
    public String getWorkedHoursDisplay() { return workedHoursDisplay; }
    public void setWorkedHoursDisplay(String workedHoursDisplay) { this.workedHoursDisplay = workedHoursDisplay; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusLabel() { return statusLabel; }
    public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }
}
