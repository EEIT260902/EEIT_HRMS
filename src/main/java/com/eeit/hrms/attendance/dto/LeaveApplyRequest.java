package com.eeit.hrms.attendance.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveApplyRequest {

    @NotNull(message = "請選擇請假假別")
    private Long leaveTypeId;

    @NotNull(message = "請選擇請假開始時間")
    private LocalDateTime startAt;

    @NotNull(message = "請選擇請假結束時間")
    private LocalDateTime endAt;

    @NotBlank(message = "請填寫請假事由")
    @Size(max = 500, message = "請假事由不可超過 500 字")
    private String reason;

    public Long getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(Long leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
