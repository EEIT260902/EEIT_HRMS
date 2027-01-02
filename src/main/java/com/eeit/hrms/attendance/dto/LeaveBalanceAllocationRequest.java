package com.eeit.hrms.attendance.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveBalanceAllocationRequest {
    @NotEmpty(message = "請至少選擇一位員工")
    @Size(max = 500, message = "單次最多配發 500 位員工")
    private List<@NotNull Long> employeeIds;
    @NotNull(message = "請選擇假別")
    private Long leaveTypeId;
    @NotNull(message = "請輸入額度年度")
    private Short balanceYear;
    @NotNull(message = "請輸入配發天數")
    @DecimalMin(value = "0.00", message = "配發天數不可小於 0")
    @Digits(integer = 4, fraction = 2, message = "天數最多 4 位整數及 2 位小數")
    private BigDecimal days;
    public List<Long> getEmployeeIds() { return employeeIds; }
    public void setEmployeeIds(List<Long> employeeIds) { this.employeeIds = employeeIds; }
    public Long getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(Long leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public Short getBalanceYear() { return balanceYear; }
    public void setBalanceYear(Short balanceYear) { this.balanceYear = balanceYear; }
    public BigDecimal getDays() { return days; }
    public void setDays(BigDecimal days) { this.days = days; }
}
