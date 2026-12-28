package com.eeit.hrms.security.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record SensitivePermissionRequestDto(
        Long requestId,
        Long requestedBy,
        String requesterName,
        Long targetUserId,
        String targetUsername,
        String targetDisplayName,
        Long permissionId,
        String permissionCode,
        String permissionName,
        String moduleCode,
        String dataScope,
        int validDays,
        String reason,
        String status,
        LocalDateTime expiresAt,
        Long executedBy,
        String executorName,
        LocalDateTime executedAt,
        LocalDateTime createdAt,
        List<ApprovalRecordItem> approvals
) {
    public record ApprovalRecordItem(
            Long approverUserId,
            String approverName,
            String decision,
            String comment,
            LocalDateTime decidedAt
    ) {
    }

    public record SubmitRequest(
            @NotNull(message = "請選擇受益帳號")
            Long targetUserId,

            @NotNull(message = "請選擇要申請的敏感權限")
            Long permissionId,

            @NotBlank(message = "請選擇資料範圍")
            String dataScope,

            @Min(value = 1, message = "授權天數至少 1 天")
            @Max(value = 365, message = "授權天數上限 365 天")
            int validDays,

            @NotBlank(message = "請填寫申請事由")
            @Size(max = 500, message = "申請事由請勿超過 500 字")
            String reason
    ) {
    }

    public record ReviewRequest(
            @NotBlank(message = "請選擇覆核結果")
            String decision,

            @Size(max = 500, message = "覆核意見請勿超過 500 字")
            String comment
    ) {
    }
}
