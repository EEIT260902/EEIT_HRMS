package com.eeit.hrms.security.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record RolePermissionMatrixDto(
        Long roleId,
        String roleCode,
        String roleName,
        Boolean isProtected,
        Boolean isActive,
        /** permissionId -> dataScope (SELF / DIRECT_REPORTS / ASSIGNED / ALL) */
        Map<Long, String> grantedScopes
) {
    public record CreateRoleRequest(
            @NotBlank(message = "角色代碼不可為空")
            @Size(max = 40, message = "角色代碼不可超過 40 字元")
            String roleCode,

            @NotBlank(message = "角色名稱不可為空")
            @Size(max = 100, message = "角色名稱不可超過 100 字元")
            String roleName
    ) {
    }

    public record PermissionGrantItem(
            @NotNull(message = "權限 ID 不可為空")
            Long permissionId,

            @NotBlank(message = "資料範圍不可為空")
            String dataScope
    ) {
    }

    public record UpdateMatrixRequest(
            @Valid
            List<PermissionGrantItem> grants
    ) {
    }

    public record PermissionCatalogItem(
            Long permissionId,
            String permissionCode,
            String permissionName,
            String moduleCode,
            Boolean isSensitive
    ) {
    }
}
