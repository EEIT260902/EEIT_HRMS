package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ResignationDto(
        Long requestId,
        Long employeeId,
        String employeeNo,
        String employeeName,
        String avatarUrl,
        String departmentName,
        String positionName,
        Long managerId,
        String managerName,
        String employmentStatus,
        String resignationType,
        LocalDate expectedLastDay,
        String reason,
        String handoverNotes,
        String status,
        Long reviewedBy,
        LocalDateTime reviewedAt,
        String reviewComment,
        LocalDateTime createdAt
) {
    public record SubmitRequest(
            @NotBlank(message = "請選擇離職類別")
            @Size(max = 30, message = "離職類別不可超過 30 字元")
            String resignationType,

            @NotNull(message = "請選擇預計最後在職日")
            LocalDate expectedLastDay,

            @NotBlank(message = "請填寫離職事由")
            @Size(max = 500, message = "離職事由不可超過 500 字元")
            String reason,

            @Size(max = 1000, message = "交接說明不可超過 1000 字元")
            String handoverNotes
    ) {
    }

    public record ReviewRequest(
            @NotBlank(message = "請選擇審核結果")
            String decision,

            @Size(max = 500, message = "審核意見不可超過 500 字元")
            String reviewComment
    ) {
    }

    public record ExecuteTerminationRequest(
            LocalDate actualTerminationDate
    ) {
    }
}
