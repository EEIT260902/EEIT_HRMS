package com.eeit.hrms.security.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.security.dto.UserAccountDto;
import com.eeit.hrms.security.dto.UserCustomPermissionDto;
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.Role;
import com.eeit.hrms.security.entity.RolePermission;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.entity.UserPermissionGrant;
import com.eeit.hrms.security.entity.UserRole;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.RolePermissionRepository;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.repository.UserRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class AccountAdminService {

    private static final Set<String> VALID_SCOPES = Set.of("SELF", "DIRECT_REPORTS", "ASSIGNED", "ALL");

    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionGrantRepository grantRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AvatarStorageService avatarStorageService;
    private final AuditLogService auditLogService;

    public AccountAdminService(UserAccountRepository userAccountRepository,
                               RoleRepository roleRepository,
                               UserRoleRepository userRoleRepository,
                               RolePermissionRepository rolePermissionRepository,
                               PermissionRepository permissionRepository,
                               UserPermissionGrantRepository grantRepository,
                               EmployeeRepository employeeRepository,
                               PasswordEncoder passwordEncoder,
                               CurrentUserProvider currentUserProvider,
                               AvatarStorageService avatarStorageService,
                               AuditLogService auditLogService) {
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.permissionRepository = permissionRepository;
        this.grantRepository = grantRepository;
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.avatarStorageService = avatarStorageService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserAccountDto> findAllAccounts() {
        List<UserAccount> accounts = userAccountRepository.findAllWithEmployee();
        List<UserRole> allUserRoles = userRoleRepository.findAllWithUserAndRole();

        Map<Long, List<Role>> rolesByUser = new LinkedHashMap<>();
        for (UserRole ur : allUserRoles) {
            rolesByUser.computeIfAbsent(ur.getUser().getUserId(), k -> new ArrayList<>())
                    .add(ur.getRole());
        }

        Map<Long, Long> grantCounts = new LinkedHashMap<>();
        for (Object[] row : grantRepository.countActiveGrantsGroupedByUser(LocalDateTime.now())) {
            grantCounts.put((Long) row[0], (Long) row[1]);
        }

        return accounts.stream()
                .map(u -> toDto(u,
                        rolesByUser.getOrDefault(u.getUserId(), List.of()),
                        grantCounts.getOrDefault(u.getUserId(), 0L)))
                .toList();
    }

    @Transactional
    public UserAccountDto createAccount(UserAccountDto.CreateRequest req) {
        String username = req.username().trim();
        Employee emp = null;
        if (req.employeeId() != null) {
            if (userAccountRepository.existsByEmployee_EmployeeId(req.employeeId())) {
                throw new BusinessException("此員工已綁定系統帳號，請勿重複建立");
            }
            emp = employeeRepository.findByIdWithDetails(req.employeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));
            if (EmploymentStatus.isSeparatedCode(emp.getEmploymentStatus())) {
                throw new BusinessException("已離退人員無法開通系統帳號");
            }
            username = emp.getEmployeeNo();
        }
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("帳號名稱「" + username + "」已存在，請改用其他名稱");
        }

        List<Role> roles = roleRepository.findAllById(req.roleIds());
        if (roles.isEmpty()) {
            throw new BusinessException("請至少選擇一項有效角色");
        }
        validateRoleCompatibility(roles, emp == null);

        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(req.rawPassword().trim()));
        account.setEmployee(emp);
        account.setIsActive(true);
        account.setAccountLocked(false);
        account.setSecurityVersion(1);
        UserAccount saved = userAccountRepository.save(account);

        Long operatorId = currentUserProvider.getCurrentUserId();
        for (Role r : roles) {
            userRoleRepository.save(new UserRole(saved, r, operatorId));
        }

        auditLogService.record(operatorId, "USER_CREATE", "SEC",
                "user_accounts", String.valueOf(saved.getUserId()),
                "SUCCESS", null, "建立帳號：" + saved.getUsername());
        return toDto(saved, roles, 0L);
    }

    @Transactional
    public UserAccountDto updateUserRoles(Long userId, UserAccountDto.UpdateRolesRequest req) {
        UserAccount user = userAccountRepository.findByIdWithEmployee(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));

        List<Role> roles = roleRepository.findAllById(req.roleIds());
        if (roles.isEmpty()) {
            throw new BusinessException("請至少為帳號保留一項有效角色");
        }
        validateRoleCompatibility(roles, user.getEmployee() == null);

        userRoleRepository.deleteByUserId(userId);
        userRoleRepository.flush();

        Long operatorId = currentUserProvider.getCurrentUserId();
        for (Role r : roles) {
            userRoleRepository.save(new UserRole(user, r, operatorId));
        }

        user.bumpSecurityVersion();
        UserAccount saved = userAccountRepository.save(user);

        long grantCount = grantRepository.findActiveGrantsByUserId(userId, LocalDateTime.now()).size();
        auditLogService.record(operatorId, "USER_ROLES_UPDATE", "SEC",
                "user_accounts", String.valueOf(userId),
                "SUCCESS", null, "更新帳號角色：" + user.getUsername());
        return toDto(saved, roles, grantCount);
    }

    @Transactional
    public UserAccountDto updateAccountEmployee(Long userId, UserAccountDto.UpdateEmployeeRequest req) {
        UserAccount user = userAccountRepository.findByIdWithEmployee(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));

        List<Role> roles = userRoleRepository.findActiveRolesByUserId(userId)
                .stream()
                .map(UserRole::getRole)
                .toList();

        Employee newEmp = null;
        Long targetEmpId = req != null ? req.employeeId() : null;
        if (targetEmpId != null) {
            userAccountRepository.findByEmployee_EmployeeId(targetEmpId).ifPresent(existing -> {
                if (!Objects.equals(existing.getUserId(), userId)) {
                    throw new BusinessException("此員工已綁定其他系統帳號（" + existing.getUsername() + "），請勿重複綁定");
                }
            });
            newEmp = employeeRepository.findByIdWithDetails(targetEmpId)
                    .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));
            if (EmploymentStatus.isSeparatedCode(newEmp.getEmploymentStatus())) {
                throw new BusinessException("已離退人員無法綁定系統帳號");
            }
        }

        validateRoleCompatibility(roles, newEmp == null);

        if (newEmp != null) {
            String empNo = newEmp.getEmployeeNo();
            if (!user.getUsername().equalsIgnoreCase(empNo)
                    && userAccountRepository.existsByUsernameIgnoreCase(empNo)) {
                throw new BusinessException("員工編號帳號「" + empNo + "」已被其他帳號使用");
            }
            user.setUsername(empNo);
        }
        user.setEmployee(newEmp);
        user.bumpSecurityVersion();
        UserAccount saved = userAccountRepository.save(user);

        long grantCount = grantRepository.findActiveGrantsByUserId(userId, LocalDateTime.now()).size();
        Long operatorId = currentUserProvider.getCurrentUserId();
        String bindDesc = newEmp != null
                ? newEmp.getEmployeeNo() + " " + newEmp.getFullName()
                : "未關聯員工（系統管理帳號）";
        auditLogService.record(operatorId, "USER_BIND_EMPLOYEE", "SEC",
                "user_accounts", String.valueOf(userId),
                "SUCCESS", null, "更新帳號關聯人員：" + user.getUsername() + " -> " + bindDesc);
        return toDto(saved, roles, grantCount);
    }

    @Transactional(readOnly = true)
    public UserCustomPermissionDto getUserCustomPermissions(Long userId) {
        UserAccount user = userAccountRepository.findByIdWithEmployee(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));

        List<UserRole> userRoles = userRoleRepository.findActiveRolesByUserId(userId);
        List<Long> roleIds = userRoles.stream().map(ur -> ur.getRole().getRoleId()).toList();
        List<String> roleNames = userRoles.stream().map(ur -> ur.getRole().getRoleName()).toList();

        Map<Long, String> inheritedScopes = new LinkedHashMap<>();
        if (!roleIds.isEmpty()) {
            for (RolePermission rp : rolePermissionRepository.findActiveByRoleIds(roleIds)) {
                Long pid = rp.getPermission().getPermissionId();
                DataScope scope = DataScope.valueOf(rp.getDataScope());
                if (inheritedScopes.containsKey(pid)) {
                    DataScope prev = DataScope.valueOf(inheritedScopes.get(pid));
                    inheritedScopes.put(pid, DataScope.max(prev, scope).name());
                } else {
                    inheritedScopes.put(pid, scope.name());
                }
            }
        }

        List<UserCustomPermissionDto.CustomGrantItem> grants = grantRepository
                .findActiveGrantsByUserId(userId, LocalDateTime.now())
                .stream()
                .map(g -> new UserCustomPermissionDto.CustomGrantItem(
                        g.getGrantId(),
                        g.getPermission().getPermissionId(),
                        g.getPermission().getPermissionCode(),
                        g.getPermission().getPermissionName(),
                        g.getPermission().getModuleCode(),
                        g.getDataScope(),
                        g.getValidFrom(),
                        g.getValidUntil(),
                        g.getReason()
                ))
                .toList();

        String displayName = user.getEmployee() != null
                ? user.getEmployee().getFullName() + " (" + user.getUsername() + ")"
                : user.getUsername();

        return new UserCustomPermissionDto(
                user.getUserId(),
                user.getUsername(),
                displayName,
                roleNames,
                inheritedScopes,
                grants
        );
    }

    @Transactional
    public UserCustomPermissionDto grantCustomPermission(Long targetUserId,
                                                         UserCustomPermissionDto.CreateGrantRequest req) {
        Long operatorId = currentUserProvider.getCurrentUserId();
        if (operatorId == null) {
            throw new BusinessException("請先登入管理員帳號");
        }
        if (Objects.equals(operatorId, targetUserId)) {
            throw new BusinessException("基於權限控管原則，無法為本人帳號設定個人客製權限，請由其他管理員辦理");
        }

        UserAccount targetUser = userAccountRepository.findByIdWithEmployee(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));
        Permission perm = permissionRepository.findById(req.permissionId())
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的功能權限"));

        String scope = req.dataScope().trim().toUpperCase();
        if (!VALID_SCOPES.contains(scope)) {
            throw new BusinessException("資料範圍設定不正確");
        }

        boolean isTargetSysAdmin = userRoleRepository.findActiveRolesByUserId(targetUserId).stream()
                .anyMatch(ur -> "SYS_ADMIN".equalsIgnoreCase(ur.getRole().getRoleCode()))
                || targetUser.getEmployee() == null;
        if (isTargetSysAdmin && perm.getPermissionCode().startsWith("SALARY_")) {
            throw new BusinessException("系統管理員帳號依職責分離規範，無法授予薪酬相關權限");
        }

        LocalDateTime now = LocalDateTime.now();
        if (req.validUntil() == null || !req.validUntil().isAfter(now.plusMinutes(1))) {
            throw new BusinessException("授權到期時間需晚於目前時間");
        }

        List<UserPermissionGrant> existing = grantRepository.findActiveGrantsByUserId(targetUserId, now);
        for (UserPermissionGrant oldGrant : existing) {
            if (Objects.equals(oldGrant.getPermission().getPermissionId(), perm.getPermissionId())) {
                oldGrant.setRevokedBy(operatorId);
                oldGrant.setRevokedAt(now);
                grantRepository.save(oldGrant);
            }
        }

        UserPermissionGrant grant = new UserPermissionGrant();
        grant.setUser(targetUser);
        grant.setPermission(perm);
        grant.setDataScope(scope);
        grant.setValidFrom(now);
        grant.setValidUntil(req.validUntil());
        grant.setGrantedBy(operatorId);
        grant.setReason(req.reason().trim());
        grantRepository.save(grant);

        targetUser.bumpSecurityVersion();
        userAccountRepository.save(targetUser);

        auditLogService.record(operatorId, "USER_CUSTOM_PERM_GRANT", "SEC",
                "user_permission_grants", String.valueOf(targetUserId),
                "SUCCESS", null,
                "授予個人客製權限：" + targetUser.getUsername() + " -> " + perm.getPermissionCode() + " (" + scope + ")");

        return getUserCustomPermissions(targetUserId);
    }

    @Transactional
    public UserCustomPermissionDto revokeCustomPermission(Long targetUserId, Long grantId) {
        Long operatorId = currentUserProvider.getCurrentUserId();
        UserAccount targetUser = userAccountRepository.findByIdWithEmployee(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));

        UserPermissionGrant grant = grantRepository.findByGrantIdAndUserId(grantId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的個人權限紀錄"));

        if (grant.getRevokedAt() == null) {
            grant.setRevokedBy(operatorId);
            grant.setRevokedAt(LocalDateTime.now());
            grantRepository.save(grant);

            targetUser.bumpSecurityVersion();
            userAccountRepository.save(targetUser);

            auditLogService.record(operatorId, "USER_CUSTOM_PERM_REVOKE", "SEC",
                    "user_permission_grants", String.valueOf(grantId),
                    "SUCCESS", null,
                    "移除個人客製權限：" + targetUser.getUsername() + " #" + grantId);
        }

        return getUserCustomPermissions(targetUserId);
    }

    @Transactional
    public UserAccountDto toggleAccountActive(Long userId, boolean targetActive) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        if (!targetActive && Objects.equals(currentUserId, userId)) {
            throw new BusinessException("無法停用目前登入中的本人帳號");
        }
        UserAccount user = userAccountRepository.findByIdWithEmployee(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));

        if (targetActive && user.getEmployee() != null
                && EmploymentStatus.isSeparatedCode(user.getEmployee().getEmploymentStatus())) {
            throw new BusinessException("此帳號關聯之人員已離退，無法重新啟用帳號");
        }

        user.setIsActive(targetActive);
        user.bumpSecurityVersion();
        UserAccount saved = userAccountRepository.save(user);

        List<Role> roles = userRoleRepository.findActiveRolesByUserId(userId)
                .stream().map(UserRole::getRole).toList();
        long grantCount = grantRepository.findActiveGrantsByUserId(userId, LocalDateTime.now()).size();

        auditLogService.record(currentUserId, targetActive ? "USER_ENABLE" : "USER_DISABLE", "SEC",
                "user_accounts", String.valueOf(userId),
                "SUCCESS", null, (targetActive ? "啟用帳號：" : "停用帳號：") + user.getUsername());
        return toDto(saved, roles, grantCount);
    }

    @Transactional
    public void unlockAccount(Long userId) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userAccountRepository.save(user);

        auditLogService.record(currentUserProvider.getCurrentUserId(), "USER_UNLOCK", "SEC",
                "user_accounts", String.valueOf(userId),
                "SUCCESS", null, "解除帳號鎖定：" + user.getUsername());
    }

    @Transactional
    public void resetPassword(Long userId, UserAccountDto.ResetPasswordRequest req) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的系統帳號"));
        user.setPasswordHash(passwordEncoder.encode(req.newPassword().trim()));
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.bumpSecurityVersion();
        userAccountRepository.save(user);

        auditLogService.record(currentUserProvider.getCurrentUserId(), "USER_RESET_PASSWORD", "SEC",
                "user_accounts", String.valueOf(userId),
                "SUCCESS", null, "重設帳號密碼：" + user.getUsername());
    }

    private void validateRoleCompatibility(List<Role> roles, boolean unlinkedAdminAccount) {
        boolean hasSysAdmin = unlinkedAdminAccount || roles.stream()
                .anyMatch(r -> "SYS_ADMIN".equalsIgnoreCase(r.getRoleCode()));
        if (!hasSysAdmin) {
            return;
        }
        List<Long> roleIds = roles.stream().map(Role::getRoleId).toList();
        boolean hasPayrollPerm = roles.stream().anyMatch(r -> r.getRoleCode().toUpperCase().contains("PAYROLL"))
                || (!roleIds.isEmpty() && rolePermissionRepository.findActiveByRoleIds(roleIds).stream()
                .anyMatch(rp -> rp.getPermission().getPermissionCode().startsWith("SALARY_")));
        if (hasPayrollPerm) {
            throw new BusinessException("依職責分離規範，系統管理員角色不可與薪酬相關角色同時指派");
        }
    }

    private UserAccountDto toDto(UserAccount u, List<Role> roles, long customGrantCount) {
        Employee e = u.getEmployee();
        Long empId = e != null ? e.getEmployeeId() : null;
        return new UserAccountDto(
                u.getUserId(),
                u.getUsername(),
                empId,
                e != null ? e.getEmployeeNo() : null,
                e != null ? e.getFullName() : null,
                (e != null && e.getDepartment() != null) ? e.getDepartment().getDepartmentName() : null,
                avatarStorageService.resolveAccountAvatarUrl(u.getUserId(), empId),
                u.getIsActive(),
                u.getAccountLocked(),
                u.getSecurityVersion(),
                u.getLastLoginAt(),
                roles.stream().map(Role::getRoleId).toList(),
                roles.stream().map(Role::getRoleName).toList(),
                customGrantCount
        );
    }
}
