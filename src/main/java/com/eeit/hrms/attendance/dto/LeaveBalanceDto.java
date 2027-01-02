package com.eeit.hrms.attendance.dto;

import java.math.BigDecimal;

public class LeaveBalanceDto {
    private Long leaveBalanceId;
    private Long leaveTypeId;
    private String leaveTypeCode;
    private String leaveTypeName;
    private BigDecimal paidRatio;
    private Boolean requiresBalance;
    private Short balanceYear;
    private Integer allocatedMinutes;
    private Integer usedMinutes;
    private Integer remainingMinutes;
    private Integer pendingMinutes;
    private String pendingHoursDisplay;
    private String allocatedHoursDisplay;
    private String usedHoursDisplay;
    private String remainingHoursDisplay;

    public Long getLeaveBalanceId() { return leaveBalanceId; }
    public void setLeaveBalanceId(Long leaveBalanceId) { this.leaveBalanceId = leaveBalanceId; }
    public Long getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(Long leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public String getLeaveTypeCode() { return leaveTypeCode; }
    public void setLeaveTypeCode(String leaveTypeCode) { this.leaveTypeCode = leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public void setLeaveTypeName(String leaveTypeName) { this.leaveTypeName = leaveTypeName; }
    public BigDecimal getPaidRatio() { return paidRatio; }
    public void setPaidRatio(BigDecimal paidRatio) { this.paidRatio = paidRatio; }
    public Boolean getRequiresBalance() { return requiresBalance; }
    public void setRequiresBalance(Boolean requiresBalance) { this.requiresBalance = requiresBalance; }
    public Short getBalanceYear() { return balanceYear; }
    public void setBalanceYear(Short balanceYear) { this.balanceYear = balanceYear; }
    public Integer getAllocatedMinutes() { return allocatedMinutes; }
    public void setAllocatedMinutes(Integer allocatedMinutes) { this.allocatedMinutes = allocatedMinutes; }
    public Integer getUsedMinutes() { return usedMinutes; }
    public void setUsedMinutes(Integer usedMinutes) { this.usedMinutes = usedMinutes; }
    public Integer getPendingMinutes() { return pendingMinutes; }
    public void setPendingMinutes(Integer pendingMinutes) { this.pendingMinutes = pendingMinutes; }
    public String getPendingHoursDisplay() { return pendingHoursDisplay; }
    public void setPendingHoursDisplay(String pendingHoursDisplay) { this.pendingHoursDisplay = pendingHoursDisplay; }
    public Integer getRemainingMinutes() { return remainingMinutes; }
    public void setRemainingMinutes(Integer remainingMinutes) { this.remainingMinutes = remainingMinutes; }
    public String getAllocatedHoursDisplay() { return allocatedHoursDisplay; }
    public void setAllocatedHoursDisplay(String allocatedHoursDisplay) { this.allocatedHoursDisplay = allocatedHoursDisplay; }
    public String getUsedHoursDisplay() { return usedHoursDisplay; }
    public void setUsedHoursDisplay(String usedHoursDisplay) { this.usedHoursDisplay = usedHoursDisplay; }
    public String getRemainingHoursDisplay() { return remainingHoursDisplay; }
    public void setRemainingHoursDisplay(String remainingHoursDisplay) { this.remainingHoursDisplay = remainingHoursDisplay; }
}
