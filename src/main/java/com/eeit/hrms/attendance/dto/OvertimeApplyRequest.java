package com.eeit.hrms.attendance.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class OvertimeApplyRequest {
    @NotNull private LocalDateTime startAt;
    @NotNull private LocalDateTime endAt;
    @NotBlank @Size(max = 30) private String overtimeType;
    @NotBlank @Size(max = 500) private String reason;
    public LocalDateTime getStartAt(){return startAt;} public void setStartAt(LocalDateTime v){startAt=v;}
    public LocalDateTime getEndAt(){return endAt;} public void setEndAt(LocalDateTime v){endAt=v;}
    public String getOvertimeType(){return overtimeType;} public void setOvertimeType(String v){overtimeType=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
}
