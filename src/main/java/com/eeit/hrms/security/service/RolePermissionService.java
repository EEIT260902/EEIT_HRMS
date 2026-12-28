package com.eeit.hrms.security.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.security.dto.RolePermissionMatrixDto;
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.Role;
import com.eeit.hrms.security.entity.RolePermission;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.RolePermissionRepository;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RolePermissionService {

    private static final Set<String> VALID_SCOPES = Set.of("SELF", "DIRECT_REPORTS", "ASSIGNED", "ALL");

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    public RolePermissionService(RoleRepository roleRepository,
                                 PermissionRepository permissionRepository,
                                 RolePermissionRepository rolePermissionRepository,
                                 UserAccountRepository userAccountRepository,
                                 CurrentUserProvider currentUserProvider,
                                 AuditLogService auditLogService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<RolePermissionMatrixDto.PermissionCatalogItem> findActivePermissions() {
        return permissionRepository.findByIsActiveTrueOrderByModuleCodeAscPermissionIdAsc()
                .stream()
                .map(p -> new RolePermissionMatrixDto.PermissionCatalogItem(
                        p.getPermissionId(),
                        p.getPermissionCode(),
                        p.getPermissionName(),
                        p.getModuleCode(),
                        p.getIsSensitive()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RolePermissionMatrixDto> findAllRoleMatrices() {
        return roleRepository.findAllByOrderByRoleIdAsc()
                .stream()
                .map(this::buildMatrixDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public RolePermissionMatrixDto getRoleMatrix(Long roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到角色 ID: " + roleId));
        return buildMatrixDto(role);
    }

    @Transactional
    public RolePermissionMatrixDto createRole(RolePermissionMatrixDto.CreateRoleRequest req) {
        String code = req.roleCode().trim().toUpperCase();
        if (roleRepository.existsByRoleCodeIgnoreCase(code)) {
            throw new BusinessException("角色代碼 [" + code + "] 已存在");
        }
        Role role = new Role();
        role.setRoleCode(code);
        role.setRoleName(req.roleName().trim());
        role.setIsProtected(false);
        role.setIsActive(true);
        Role saved = roleRepository.save(role);

        auditLogService.record(currentUserProvider.getCurrentUserId(), "ROLE_CREATE", "SEC",
                "roles", String.valueOf(saved.getRoleId()),
                "SUCCESS", null, "新增角色: " + saved.getRoleCode());
        return buildMatrixDto(saved);
    }

    @Transactional
    public RolePermissionMatrixDto toggleRoleActive(Long roleId, boolean active) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到角色 ID: " + roleId));
        if (!active && Boolean.TRUE.equals(role.getIsProtected())) {
            throw new BusinessException("系統核心保護角色 [" + role.getRoleName() + "] 禁止停用");
        }
        role.setIsActive(active);
        Role saved = roleRepository.save(role);
        userAccountRepository.incrementSecurityVersionByRoleId(roleId);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                active ? "ROLE_ENABLE" : "ROLE_DISABLE", "SEC",
                "roles", String.valueOf(roleId),
                "SUCCESS", null, (active ? "啟用角色: " : "停用角色: ") + role.getRoleCode());
        return buildMatrixDto(saved);
    }

    /**
     * 儲存角色權限與 4 層資料範圍矩陣，並批次遞增擁有該角色之所有帳號 security_version + 1。
     */
    @Transactional
    public RolePermissionMatrixDto updateRolePermissions(Long roleId, RolePermissionMatrixDto.UpdateMatrixRequest req) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("找不到角色 ID: " + roleId));

        Map<Long, Permission> permMap = new LinkedHashMap<>();
        for (Permission p : permissionRepository.findAll()) {
            permMap.put(p.getPermissionId(), p);
        }

        if ("SYS_ADMIN".equalsIgnoreCase(role.getRoleCode()) && req.grants() != null) {
            for (RolePermissionMatrixDto.PermissionGrantItem item : req.grants()) {
                Permission p = permMap.get(item.permissionId());
                if (p != null && (p.getPermissionCode().startsWith("SALARY_"))) {
                    throw new BusinessException("系統管理員角色依權限分立原則，無法開啟薪酬相關權限");
                }
            }
        }

        rolePermissionRepository.deleteByRoleId(roleId);
        rolePermissionRepository.flush();

        Long operatorId = currentUserProvider.getCurrentUserId();
        if (req.grants() != null) {
            // 同一 permissionId 若前端傳入多筆，取最高層級 scope 儲存
            Map<Long, DataScope> dedup = new LinkedHashMap<>();
            for (RolePermissionMatrixDto.PermissionGrantItem item : req.grants()) {
                String scopeStr = item.dataScope().trim().toUpperCase();
                if (!VALID_SCOPES.contains(scopeStr)) {
                    throw new BusinessException("不合法的資料範圍: " + scopeStr);
                }
                if (!permMap.containsKey(item.permissionId())) {
                    throw new ResourceNotFoundException("找不到權限 ID: " + item.permissionId());
                }
                dedup.merge(item.permissionId(), DataScope.valueOf(scopeStr), DataScope::max);
            }

            for (Map.Entry<Long, DataScope> entry : dedup.entrySet()) {
                Permission perm = permMap.get(entry.getKey());
                rolePermissionRepository.save(
                        new RolePermission(role, perm, entry.getValue().name(), operatorId)
                );
            }
        }

        // 連動遞增所有綁定此角色帳號的 security_version，確保權限異動即時踢除重載
        int affectedUsers = userAccountRepository.incrementSecurityVersionByRoleId(roleId);

        auditLogService.record(operatorId, "ROLE_MATRIX_UPDATE", "SEC",
                "roles", String.valueOf(roleId),
                "SUCCESS", null,
                "更新角色權限矩陣: " + role.getRoleCode() + " (影響線上帳號版本數: " + affectedUsers + ")");

        return buildMatrixDto(role);
    }

    private RolePermissionMatrixDto buildMatrixDto(Role role) {
        List<RolePermission> rps = rolePermissionRepository.findByRoleIdWithPermission(role.getRoleId());
        Map<Long, String> scopes = new LinkedHashMap<>();
        for (RolePermission rp : rps) {
            Long permId = rp.getPermission().getPermissionId();
            DataScope current = DataScope.valueOf(rp.getDataScope());
            if (scopes.containsKey(permId)) {
                DataScope prev = DataScope.valueOf(scopes.get(permId));
                scopes.put(permId, DataScope.max(prev, current).name());
            } else {
                scopes.put(permId, current.name());
            }
        }
        return new RolePermissionMatrixDto(
                role.getRoleId(),
                role.getRoleCode(),
                role.getRoleName(),
                role.getIsProtected(),
                role.getIsActive(),
                scopes
        );
    }
}
