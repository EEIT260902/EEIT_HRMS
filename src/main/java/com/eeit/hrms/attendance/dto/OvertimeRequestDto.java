package com.eeit.hrms.attendance.dto;
public class OvertimeRequestDto {
    private Long overtimeRequestId, employeeId; private String employeeNo, employeeName, startAtDisplay, endAtDisplay, overtimeType, reason, status, statusLabel, decisionNote;
    private Integer requestedMinutes, approvedMinutes; private String requestedHoursDisplay, approvedHoursDisplay;
    public Long getOvertimeRequestId(){return overtimeRequestId;} public void setOvertimeRequestId(Long v){overtimeRequestId=v;}
    public Long getEmployeeId(){return employeeId;} public void setEmployeeId(Long v){employeeId=v;}
    public String getEmployeeNo(){return employeeNo;} public void setEmployeeNo(String v){employeeNo=v;}
    public String getEmployeeName(){return employeeName;} public void setEmployeeName(String v){employeeName=v;}
    public String getStartAtDisplay(){return startAtDisplay;} public void setStartAtDisplay(String v){startAtDisplay=v;}
    public String getEndAtDisplay(){return endAtDisplay;} public void setEndAtDisplay(String v){endAtDisplay=v;}
    public String getOvertimeType(){return overtimeType;} public void setOvertimeType(String v){overtimeType=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getStatusLabel(){return statusLabel;} public void setStatusLabel(String v){statusLabel=v;}
    public String getDecisionNote(){return decisionNote;} public void setDecisionNote(String v){decisionNote=v;}
    public Integer getRequestedMinutes(){return requestedMinutes;} public void setRequestedMinutes(Integer v){requestedMinutes=v;}
    public Integer getApprovedMinutes(){return approvedMinutes;} public void setApprovedMinutes(Integer v){approvedMinutes=v;}
    public String getRequestedHoursDisplay(){return requestedHoursDisplay;} public void setRequestedHoursDisplay(String v){requestedHoursDisplay=v;}
    public String getApprovedHoursDisplay(){return approvedHoursDisplay;} public void setApprovedHoursDisplay(String v){approvedHoursDisplay=v;}
}
