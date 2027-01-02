package com.eeit.hrms.attendance.dto;

public class LeaveRequestDto {
    private Long leaveRequestId;
    private Long employeeId;
    private String employeeNo;
    private String employeeName;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private String startAtDisplay;
    private String endAtDisplay;
    private Integer requestedMinutes;
    private String requestedHoursDisplay;
    private String reason;
    private String status;
    private String statusLabel;
    private String createdAtDisplay;
    private String decisionNote;

    public Long getLeaveRequestId() { return leaveRequestId; }
    public void setLeaveRequestId(Long leaveRequestId) { this.leaveRequestId = leaveRequestId; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getEmployeeNo() { return employeeNo; }
    public void setEmployeeNo(String employeeNo) { this.employeeNo = employeeNo; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public Long getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(Long leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public String getLeaveTypeCode() { return leaveTypeCode; }
    public void setLeaveTypeCode(String leaveTypeCode) { this.leaveTypeCode = leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public void setLeaveTypeName(String leaveTypeName) { this.leaveTypeName = leaveTypeName; }
    public String getStartAtDisplay() { return startAtDisplay; }
    public void setStartAtDisplay(String startAtDisplay) { this.startAtDisplay = startAtDisplay; }
    public String getEndAtDisplay() { return endAtDisplay; }
    public void setEndAtDisplay(String endAtDisplay) { this.endAtDisplay = endAtDisplay; }
    public Integer getRequestedMinutes() { return requestedMinutes; }
    public void setRequestedMinutes(Integer requestedMinutes) { this.requestedMinutes = requestedMinutes; }
    public String getRequestedHoursDisplay() { return requestedHoursDisplay; }
    public void setRequestedHoursDisplay(String requestedHoursDisplay) { this.requestedHoursDisplay = requestedHoursDisplay; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusLabel() { return statusLabel; }
    public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }
    public String getCreatedAtDisplay() { return createdAtDisplay; }
    public void setCreatedAtDisplay(String createdAtDisplay) { this.createdAtDisplay = createdAtDisplay; }
    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
}
