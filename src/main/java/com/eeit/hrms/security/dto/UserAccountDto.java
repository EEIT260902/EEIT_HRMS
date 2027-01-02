package com.eeit.hrms.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record UserAccountDto(
        Long userId,
        String username,
        Long employeeId,
        String employeeNo,
        String employeeName,
        String departmentName,
        String avatarUrl,
        Boolean isActive,
        Boolean accountLocked,
        Integer securityVersion,
        LocalDateTime lastLoginAt,
        List<Long> roleIds,
        List<String> roleNames,
        long customGrantCount
) {
    public record CreateRequest(
            @NotBlank(message = "請輸入登入帳號")
            @Size(min = 3, max = 50, message = "帳號長度需介於 3 至 50 字元")
            String username,

            @NotBlank(message = "請輸入初始密碼")
            @Size(min = 6, max = 100, message = "密碼長度至少需 6 個字元")
            String rawPassword,

            Long employeeId,

            @NotEmpty(message = "請至少指派一項角色")
            List<Long> roleIds
    ) {
    }

    public record UpdateRolesRequest(
            @NotEmpty(message = "請至少保留一項角色")
            List<Long> roleIds
    ) {
    }

    public record UpdateEmployeeRequest(
            Long employeeId
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "請輸入新密碼")
            @Size(min = 6, max = 100, message = "新密碼長度至少需 6 個字元")
            String newPassword
    ) {
    }
}
