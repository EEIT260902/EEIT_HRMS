package com.eeit.hrms.attendance.dto;

import java.time.LocalDate;

public class AttendanceRecordDto {

    private Long attendanceId;
    private Long employeeId;
    private String employeeNo;
    private String employeeName;
    private Long shiftId;
    private String shiftCode;
    private String shiftName;
    private String shiftTimeRange;
    private LocalDate workDate;
    private String clockInTime;
    private String clockOutTime;
    private String clockInMethod;
    private String clockOutMethod;
    private String clockInLocation;
    private String clockOutLocation;
    private Integer workedMinutes;
    private String workedHoursDisplay;
    private String status;
    private String statusLabel;
    private String remark;

    public Long getAttendanceId() { return attendanceId; }
    public void setAttendanceId(Long attendanceId) { this.attendanceId = attendanceId; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getEmployeeNo() { return employeeNo; }
    public void setEmployeeNo(String employeeNo) { this.employeeNo = employeeNo; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public Long getShiftId() { return shiftId; }
    public void setShiftId(Long shiftId) { this.shiftId = shiftId; }
    public String getShiftCode() { return shiftCode; }
    public void setShiftCode(String shiftCode) { this.shiftCode = shiftCode; }
    public String getShiftName() { return shiftName; }
    public void setShiftName(String shiftName) { this.shiftName = shiftName; }
    public String getShiftTimeRange() { return shiftTimeRange; }
    public void setShiftTimeRange(String shiftTimeRange) { this.shiftTimeRange = shiftTimeRange; }
    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public String getClockInTime() { return clockInTime; }
    public void setClockInTime(String clockInTime) { this.clockInTime = clockInTime; }
    public String getClockOutTime() { return clockOutTime; }
    public void setClockOutTime(String clockOutTime) { this.clockOutTime = clockOutTime; }
    public String getClockInMethod() { return clockInMethod; }
    public void setClockInMethod(String clockInMethod) { this.clockInMethod = clockInMethod; }
    public String getClockOutMethod() { return clockOutMethod; }
    public void setClockOutMethod(String clockOutMethod) { this.clockOutMethod = clockOutMethod; }
    public String getClockInLocation() { return clockInLocation; }
    public void setClockInLocation(String clockInLocation) { this.clockInLocation = clockInLocation; }
    public String getClockOutLocation() { return clockOutLocation; }
    public void setClockOutLocation(String clockOutLocation) { this.clockOutLocation = clockOutLocation; }
    public Integer getWorkedMinutes() { return workedMinutes; }
    public void setWorkedMinutes(Integer workedMinutes) { this.workedMinutes = workedMinutes; }
    public String getWorkedHoursDisplay() { return workedHoursDisplay; }
    public void setWorkedHoursDisplay(String workedHoursDisplay) { this.workedHoursDisplay = workedHoursDisplay; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusLabel() { return statusLabel; }
    public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
