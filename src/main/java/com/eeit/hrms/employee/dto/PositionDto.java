package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record PositionDto(
        Long positionId,
        String positionCode,
        String positionName,
        String description,
        Boolean isActive,
        long activeEmployeeCount,
        LocalDateTime updatedAt
) {
    public record SaveRequest(
            @NotBlank(message = "職位代碼不可為空")
            @Size(max = 30, message = "職位代碼長度不可超過 30 字元")
            String positionCode,

            @NotBlank(message = "職位名稱不可為空")
            @Size(max = 100, message = "職位名稱長度不可超過 100 字元")
            String positionName,

            @Size(max = 500, message = "職位說明長度不可超過 500 字元")
            String description
    ) {
    }
}
