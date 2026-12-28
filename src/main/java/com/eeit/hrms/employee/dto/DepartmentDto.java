package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record DepartmentDto(
        Long departmentId,
        String departmentCode,
        String departmentName,
        String location,
        Boolean isActive,
        long activeEmployeeCount,
        LocalDateTime updatedAt
) {
    public record SaveRequest(
            @NotBlank(message = "部門代碼不可為空")
            @Size(max = 30, message = "部門代碼長度不可超過 30 字元")
            String departmentCode,

            @NotBlank(message = "部門名稱不可為空")
            @Size(max = 100, message = "部門名稱長度不可超過 100 字元")
            String departmentName,

            @Size(max = 100, message = "辦公地點長度不可超過 100 字元")
            String location
    ) {
    }
}
