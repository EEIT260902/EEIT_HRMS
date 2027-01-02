package com.eeit.hrms.attendance.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveTypeSaveRequest {

    @NotBlank(message = "請輸入假別代碼")
    @Size(max = 30, message = "假別代碼不可超過 30 個字元")
    private String leaveTypeCode;

    @NotBlank(message = "請輸入假別名稱")
    @Size(max = 100, message = "假別名稱不可超過 100 個字元")
    private String leaveTypeName;

    @NotNull(message = "請設定給薪比例")
    @DecimalMin(value = "0.0", message = "給薪比例不可小於 0")
    @DecimalMax(value = "1.0", message = "給薪比例不可大於 1")
    private BigDecimal paidRatio;

    @NotNull(message = "請設定是否需要假別額度")
    private Boolean requiresBalance;

    public String getLeaveTypeCode() { return leaveTypeCode; }
    public void setLeaveTypeCode(String leaveTypeCode) { this.leaveTypeCode = leaveTypeCode; }
    public String getLeaveTypeName() { return leaveTypeName; }
    public void setLeaveTypeName(String leaveTypeName) { this.leaveTypeName = leaveTypeName; }
    public BigDecimal getPaidRatio() { return paidRatio; }
    public void setPaidRatio(BigDecimal paidRatio) { this.paidRatio = paidRatio; }
    public Boolean getRequiresBalance() { return requiresBalance; }
    public void setRequiresBalance(Boolean requiresBalance) { this.requiresBalance = requiresBalance; }
}
