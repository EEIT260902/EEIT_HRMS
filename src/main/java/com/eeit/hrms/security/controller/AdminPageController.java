package com.eeit.hrms.security.controller;

import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.security.dto.RolePermissionMatrixDto;
import com.eeit.hrms.security.dto.UserAccountDto;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.service.AccountAdminService;
import com.eeit.hrms.security.service.AuditLogQueryService;
import com.eeit.hrms.security.service.RolePermissionService;
import com.eeit.hrms.security.service.SensitivePermissionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminPageController {

    private final AccountAdminService accountAdminService;
    private final RolePermissionService rolePermissionService;
    private final SensitivePermissionService sensitivePermissionService;
    private final AuditLogQueryService auditLogQueryService;
    private final RoleRepository roleRepository;
    private final UserPermissionGrantRepository grantRepository;
    private final EmployeeQueryService employeeQueryService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;

    public AdminPageController(AccountAdminService accountAdminService,
                               RolePermissionService rolePermissionService,
                               SensitivePermissionService sensitivePermissionService,
                               AuditLogQueryService auditLogQueryService,
                               RoleRepository roleRepository,
                               UserPermissionGrantRepository grantRepository,
                               EmployeeQueryService employeeQueryService,
                               EmployeeRepository employeeRepository,
                               DepartmentRepository departmentRepository,
                               PositionRepository positionRepository) {
        this.accountAdminService = accountAdminService;
        this.rolePermissionService = rolePermissionService;
        this.sensitivePermissionService = sensitivePermissionService;
        this.auditLogQueryService = auditLogQueryService;
        this.roleRepository = roleRepository;
        this.grantRepository = grantRepository;
        this.employeeQueryService = employeeQueryService;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE','ROLE_READ','ROLE_MANAGE')")
    public String adminConsole(Model model) {
        List<UserAccountDto> accounts = accountAdminService.findAllAccounts();
        long totalAccounts = accounts.size();
        long activeAccounts = accounts.stream().filter(u -> Boolean.TRUE.equals(u.isActive())).count();
        long lockedAccounts = accounts.stream().filter(u -> Boolean.TRUE.equals(u.accountLocked())).count();
        long activeCustomGrants = grantRepository.countActiveGrantsGroupedByUser(LocalDateTime.now())
                .stream().mapToLong(r -> (Long) r[1]).sum();

        model.addAttribute("totalAccounts", totalAccounts);
        model.addAttribute("activeAccounts", activeAccounts);
        model.addAttribute("lockedAccounts", lockedAccounts);
        model.addAttribute("activeCustomGrants", activeCustomGrants);
        model.addAttribute("pendingSensitiveCount", sensitivePermissionService.countActionableRequests());
        model.addAttribute("pendingSensitiveRequests", sensitivePermissionService.findPendingOrApprovedRequests());
        model.addAttribute("deniedEventCount", auditLogQueryService.countSecurityDeniedOrFailed());
        model.addAttribute("recentLogs", auditLogQueryService.findRecentLogs());
        model.addAttribute("rosterEmployeeCount", employeeRepository.countByEmploymentStatusNotIn(EmploymentStatus.SEPARATED_CODES));
        model.addAttribute("activeDeptCount", departmentRepository.countByIsActiveTrue());
        model.addAttribute("activePosCount", positionRepository.countByIsActiveTrue());
        return "admin/console";
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE')")
    public String usersPage(Model model) {
        List<UserAccountDto> accounts = accountAdminService.findAllAccounts();
        Set<Long> boundEmpIds = accounts.stream()
                .map(UserAccountDto::employeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<EmployeeSummaryDto> unboundEmployees = employeeQueryService.findActiveEmployees()
                .stream()
                .filter(e -> !boundEmpIds.contains(e.employeeId()))
                .toList();

        model.addAttribute("accounts", accounts);
        model.addAttribute("activeRoles", roleRepository.findByIsActiveTrueOrderByRoleIdAsc());
        model.addAttribute("permissions", rolePermissionService.findActivePermissions());
        model.addAttribute("unboundEmployees", unboundEmployees);
        return "admin/users";
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAnyAuthority('ROLE_READ','ROLE_MANAGE')")
    public String rolesPage(Model model) {
        model.addAttribute("roles", rolePermissionService.findAllRoleMatrices());
        model.addAttribute("permissions", rolePermissionService.findActivePermissions());
        return "admin/roles";
    }

    @GetMapping("/sensitive-requests")
    @PreAuthorize("hasAnyAuthority('USER_MANAGE','ROLE_MANAGE')")
    public String sensitiveRequestsPage(Model model) {
        List<RolePermissionMatrixDto.PermissionCatalogItem> allPerms = rolePermissionService.findActivePermissions();
        List<RolePermissionMatrixDto.PermissionCatalogItem> sensitivePerms = allPerms.stream()
                .filter(p -> Boolean.TRUE.equals(p.isSensitive()))
                .toList();

        model.addAttribute("requests", sensitivePermissionService.findAllRequests());
        model.addAttribute("accounts", accountAdminService.findAllAccounts());
        model.addAttribute("sensitivePermissions", sensitivePerms.isEmpty() ? allPerms : sensitivePerms);
        return "admin/sensitive-requests";
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyAuthority('USER_READ','USER_MANAGE','ROLE_READ','ROLE_MANAGE')")
    public String auditLogsPage(@RequestParam(required = false) String result,
                                @RequestParam(required = false) String moduleCode,
                                @RequestParam(required = false) String keyword,
                                Model model) {
        model.addAttribute("logs", auditLogQueryService.searchLogs(result, moduleCode, keyword));
        model.addAttribute("selectedResult", result != null ? result : "");
        model.addAttribute("selectedModule", moduleCode != null ? moduleCode : "");
        model.addAttribute("keyword", keyword != null ? keyword : "");
        return "admin/audit-logs";
    }
}
