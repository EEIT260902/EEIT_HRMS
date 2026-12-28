package com.eeit.hrms.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record UserCustomPermissionDto(
        Long userId,
        String username,
        String displayName,
        List<String> roleNames,
        Map<Long, String> roleInheritedScopes,
        List<CustomGrantItem> customGrants
) {
    public record CustomGrantItem(
            Long grantId,
            Long permissionId,
            String permissionCode,
            String permissionName,
            String moduleCode,
            String dataScope,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            String reason
    ) {
    }

    public record CreateGrantRequest(
            @NotNull(message = "請選擇要授予的功能權限")
            Long permissionId,

            @NotBlank(message = "請選擇資料範圍")
            String dataScope,

            @NotNull(message = "請設定授權到期時間")
            LocalDateTime validUntil,

            @NotBlank(message = "請填寫權限調整原因")
            @Size(max = 300, message = "調整原因請勿超過 300 字")
            String reason
    ) {
    }
}
