package com.eeit.hrms.security.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.security.dto.AuditLogItemDto;
import com.eeit.hrms.security.dto.RolePermissionMatrixDto;
import com.eeit.hrms.security.dto.SensitivePermissionRequestDto;
import com.eeit.hrms.security.dto.UserAccountDto;
import com.eeit.hrms.security.dto.UserCustomPermissionDto;
import com.eeit.hrms.security.service.AccountAdminService;
import com.eeit.hrms.security.service.AuditLogQueryService;
import com.eeit.hrms.security.service.DynamicKeyService;
import com.eeit.hrms.security.service.RolePermissionService;
import com.eeit.hrms.security.service.SensitivePermissionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private static final String DYNAMIC_KEY_HEADER = "X-Dynamic-Auth-Key";

    private final AccountAdminService accountAdminService;
    private final RolePermissionService rolePermissionService;
    private final SensitivePermissionService sensitivePermissionService;
    private final AuditLogQueryService auditLogQueryService;
    private final DynamicKeyService dynamicKeyService;
    private final CurrentUserProvider currentUserProvider;

    public AdminApiController(AccountAdminService accountAdminService,
                              RolePermissionService rolePermissionService,
                              SensitivePermissionService sensitivePermissionService,
                              AuditLogQueryService auditLogQueryService,
                              DynamicKeyService dynamicKeyService,
                              CurrentUserProvider currentUserProvider) {
        this.accountAdminService = accountAdminService;
        this.rolePermissionService = rolePermissionService;
        this.sensitivePermissionService = sensitivePermissionService;
        this.auditLogQueryService = auditLogQueryService;
        this.dynamicKeyService = dynamicKeyService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/security/dynamic-key")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public ApiResponse<DynamicKeyService.DynamicKeyResponse> issueDynamicKey(
            @RequestBody(required = false) Map<String, String> body) {
        String summary = body != null ? body.get("actionSummary") : null;
        return ApiResponse.ok("已產生動態授權金鑰",
                dynamicKeyService.generateKey(currentUserProvider.getCurrentUserId(), summary));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE')")
    public ApiResponse<List<UserAccountDto>> listUsers() {
        return ApiResponse.ok(accountAdminService.findAllAccounts());
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserAccountDto> createUser(@Valid @RequestBody UserAccountDto.CreateRequest req) {
        return ApiResponse.ok("帳號新增完成", accountAdminService.createAccount(req));
    }

    @PutMapping("/users/{id}/roles")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserAccountDto> updateUserRoles(
            @PathVariable Long id,
            @RequestHeader(value = DYNAMIC_KEY_HEADER, required = false) String dynamicKey,
            @Valid @RequestBody UserAccountDto.UpdateRolesRequest req) {
        dynamicKeyService.verifyAndConsume(currentUserProvider.getCurrentUserId(), dynamicKey, "USER_ROLES:" + id);
        return ApiResponse.ok("角色指派已儲存", accountAdminService.updateUserRoles(id, req));
    }

    @PutMapping("/users/{id}/employee")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserAccountDto> updateUserEmployee(
            @PathVariable Long id,
            @RequestBody(required = false) UserAccountDto.UpdateEmployeeRequest req) {
        return ApiResponse.ok("帳號關聯人員已更新", accountAdminService.updateAccountEmployee(id, req));
    }

    @GetMapping("/users/{id}/permissions")
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE')")
    public ApiResponse<UserCustomPermissionDto> getUserPermissions(@PathVariable Long id) {
        return ApiResponse.ok(accountAdminService.getUserCustomPermissions(id));
    }

    @PostMapping("/users/{id}/grants")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserCustomPermissionDto> grantUserCustomPermission(
            @PathVariable Long id,
            @RequestHeader(value = DYNAMIC_KEY_HEADER, required = false) String dynamicKey,
            @Valid @RequestBody UserCustomPermissionDto.CreateGrantRequest req) {
        dynamicKeyService.verifyAndConsume(currentUserProvider.getCurrentUserId(), dynamicKey, "USER_GRANT:" + id);
        return ApiResponse.ok("個人客製權限已套用", accountAdminService.grantCustomPermission(id, req));
    }

    @DeleteMapping("/users/{id}/grants/{grantId}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserCustomPermissionDto> revokeUserCustomPermission(
            @PathVariable Long id,
            @PathVariable Long grantId,
            @RequestHeader(value = DYNAMIC_KEY_HEADER, required = false) String dynamicKey) {
        dynamicKeyService.verifyAndConsume(currentUserProvider.getCurrentUserId(), dynamicKey, "USER_REVOKE:" + grantId);
        return ApiResponse.ok("已移除客製權限", accountAdminService.revokeCustomPermission(id, grantId));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<UserAccountDto> toggleUserStatus(@PathVariable Long id,
                                                        @RequestParam boolean active) {
        String msg = active ? "帳號已啟用" : "帳號已停用";
        return ApiResponse.ok(msg, accountAdminService.toggleAccountActive(id, active));
    }

    @PostMapping("/users/{id}/unlock")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<Void> unlockUser(@PathVariable Long id) {
        accountAdminService.unlockAccount(id);
        return ApiResponse.okMessage("已解除帳號鎖定");
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody UserAccountDto.ResetPasswordRequest req) {
        accountAdminService.resetPassword(id, req);
        return ApiResponse.okMessage("密碼已完成重設");
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAnyAuthority('ROLE_READ','ROLE_MANAGE')")
    public ApiResponse<List<RolePermissionMatrixDto>> listRoles() {
        return ApiResponse.ok(rolePermissionService.findAllRoleMatrices());
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_READ','ROLE_MANAGE')")
    public ApiResponse<RolePermissionMatrixDto> getRole(@PathVariable Long id) {
        return ApiResponse.ok(rolePermissionService.getRoleMatrix(id));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ApiResponse<RolePermissionMatrixDto> createRole(@Valid @RequestBody RolePermissionMatrixDto.CreateRoleRequest req) {
        return ApiResponse.ok("角色已新增", rolePermissionService.createRole(req));
    }

    @PatchMapping("/roles/{id}/status")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ApiResponse<RolePermissionMatrixDto> toggleRoleStatus(@PathVariable Long id,
                                                                 @RequestParam boolean active) {
        String msg = active ? "角色已啟用" : "角色已停用";
        return ApiResponse.ok(msg, rolePermissionService.toggleRoleActive(id, active));
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public ApiResponse<RolePermissionMatrixDto> updateRolePermissions(
            @PathVariable Long id,
            @RequestHeader(value = DYNAMIC_KEY_HEADER, required = false) String dynamicKey,
            @Valid @RequestBody RolePermissionMatrixDto.UpdateMatrixRequest req) {
        dynamicKeyService.verifyAndConsume(currentUserProvider.getCurrentUserId(), dynamicKey, "ROLE_PERMS:" + id);
        return ApiResponse.ok("角色權限設定已儲存",
                rolePermissionService.updateRolePermissions(id, req));
    }

    @GetMapping("/sensitive-requests")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public ApiResponse<List<SensitivePermissionRequestDto>> listSensitiveRequests() {
        return ApiResponse.ok(sensitivePermissionService.findAllRequests());
    }

    @PostMapping("/sensitive-requests")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public ApiResponse<SensitivePermissionRequestDto> submitSensitiveRequest(
            @Valid @RequestBody SensitivePermissionRequestDto.SubmitRequest req) {
        return ApiResponse.ok("敏感權限申請已送出",
                sensitivePermissionService.submitRequest(req));
    }

    @PostMapping("/sensitive-requests/{id}/review")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public ApiResponse<SensitivePermissionRequestDto> reviewSensitiveRequest(
            @PathVariable Long id,
            @Valid @RequestBody SensitivePermissionRequestDto.ReviewRequest req) {
        String msg = "APPROVED".equalsIgnoreCase(req.decision())
                ? "已核准敏感權限申請"
                : "已駁回敏感權限申請";
        return ApiResponse.ok(msg, sensitivePermissionService.reviewRequest(id, req));
    }

    @PostMapping("/sensitive-requests/{id}/execute")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public ApiResponse<SensitivePermissionRequestDto> executeSensitiveRequest(
            @PathVariable Long id,
            @RequestHeader(value = DYNAMIC_KEY_HEADER, required = false) String dynamicKey) {
        dynamicKeyService.verifyAndConsume(currentUserProvider.getCurrentUserId(), dynamicKey, "SENSITIVE_EXEC:" + id);
        return ApiResponse.ok("敏感權限已生效",
                sensitivePermissionService.executeApprovedRequest(id));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE','ROLE_READ','ROLE_MANAGE')")
    public ApiResponse<List<AuditLogItemDto>> listAuditLogs(
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String moduleCode,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(auditLogQueryService.searchLogs(result, moduleCode, keyword));
    }
}
