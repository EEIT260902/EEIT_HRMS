package com.eeit.hrms;

import com.eeit.hrms.common.config.GlobalViewModelAdvice;
import com.eeit.hrms.common.controller.HomeController;
import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.service.NotificationCenterService;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.controller.EmployeePageController;
import com.eeit.hrms.employee.dto.EmployeeAnalyticsDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.employee.repository.ResignationRequestRepository;
import com.eeit.hrms.employee.service.DepartmentService;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.employee.service.EmployeeService;
import com.eeit.hrms.employee.service.PositionService;
import com.eeit.hrms.employee.service.ResignationService;
import com.eeit.hrms.security.config.SecurityConfig;
import com.eeit.hrms.security.controller.AdminPageController;
import com.eeit.hrms.security.controller.AuthController;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.model.HrmsUserDetails;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.service.AccountAdminService;
import com.eeit.hrms.security.service.AuditLogQueryService;
import com.eeit.hrms.security.service.AuditLogService;
import com.eeit.hrms.security.service.RolePermissionService;
import com.eeit.hrms.security.service.SensitivePermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        HomeController.class,
        AuthController.class,
        EmployeePageController.class,
        AdminPageController.class
})
@Import({
        SecurityConfig.class,
        CurrentUserProvider.class,
        GlobalViewModelAdvice.class
})
class UiPanelRenderingTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AvatarStorageService avatarStorageService;

    @MockitoBean
    private NotificationCenterService notificationCenterService;

    @MockitoBean
    private EmployeeQueryService employeeQueryService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private DepartmentService departmentService;

    @MockitoBean
    private PositionService positionService;

    @MockitoBean
    private ResignationService resignationService;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @MockitoBean
    private DepartmentRepository departmentRepository;

    @MockitoBean
    private PositionRepository positionRepository;

    @MockitoBean
    private ResignationRequestRepository resignationRepository;

    @MockitoBean
    private UserAccountRepository userAccountRepository;

    @MockitoBean
    private RoleRepository roleRepository;

    @MockitoBean
    private UserPermissionGrantRepository grantRepository;

    @MockitoBean
    private AccountAdminService accountAdminService;

    @MockitoBean
    private RolePermissionService rolePermissionService;

    @MockitoBean
    private SensitivePermissionService sensitivePermissionService;

    @MockitoBean
    private AuditLogQueryService auditLogQueryService;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void dualLoginPortalsRenderV61GlassAndDarkObsidianWithoutQuickChips() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("warm-minimal-backdrop")))
                .andExpect(content().string(containsString("login-card")))
                .andExpect(content().string(containsString("登入個人工作台")))
                .andExpect(content().string(not(containsString("quick-chip"))));

        mockMvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin-portal-body")))
                .andExpect(content().string(containsString("admin-login-card")))
                .andExpect(content().string(containsString("ON-PREMISES SYSTEM ADMIN")))
                .andExpect(content().string(not(containsString("quick-chip"))));
    }

    @Test
    void employeeAndHrWorkspacePanelsRenderV61CalendarRadialRingsAndSidebar() throws Exception {
        EmployeeSummaryDto hrEmp = sampleEmployee(1L, "20240301090000001", "林雅婷", "人力資源部", "人事與考勤專員",
                LocalDate.of(2024, 3, 1));
        EmployeeSummaryDto regEmp = sampleEmployee(3L, "20250210090000003", "王小明", "資訊研發部", "資深軟體工程師",
                LocalDate.of(2025, 2, 10));

        when(employeeQueryService.findEmployeeById(1L)).thenReturn(Optional.of(hrEmp));
        when(employeeQueryService.findEmployeeById(3L)).thenReturn(Optional.of(regEmp));
        when(notificationCenterService.buildNotificationsForCurrentUser(any())).thenReturn(List.of());
        when(employeeService.findVisibleEmployees()).thenReturn(List.of(hrEmp, regEmp));
        when(employeeService.findVisibleCompanyHistories(any())).thenReturn(List.of());
        EmployeeAnalyticsDto sampleAnalytics = new EmployeeAnalyticsDto(
                2, 2, 2, 0, 0, 0, 0,
                100, 0, 0, 0, 2, 100,
                1, 1, 0, 0, 2,
                List.of(new EmployeeAnalyticsDto.DeptBarItem("HR", "人力資源部", 1, 50)),
                Map.of()
        );
        when(employeeService.buildAnalytics(any(), any())).thenReturn(sampleAnalytics);
        when(employeeService.buildAnalytics(any(), any(), any())).thenReturn(sampleAnalytics);
        when(employeeService.getCurrentEmployeeProfile()).thenReturn(hrEmp);
        when(employeeService.getJobHistories(1L)).thenReturn(List.of());
        when(resignationService.findVisibleRequests()).thenReturn(List.of());

        HrmsUserDetails hrPrincipal = buildPrincipal(
                2L, 1L, "20240301090000001", "林雅婷",
                Set.of("人事與考勤人員"),
                Map.of(
                        "EMPLOYEE_READ", DataScope.ALL,
                        "EMPLOYEE_MANAGE", DataScope.ALL,
                        "DEPT_READ", DataScope.ALL,
                        "POSITION_READ", DataScope.ALL,
                        "RESIGNATION_REVIEW", DataScope.ALL,
                        "RESIGNATION_EXECUTE", DataScope.ALL,
                        "ATTENDANCE_MANAGE", DataScope.ALL
                ),
                "ROLE_HR_SPECIALIST", "EMPLOYEE_READ", "EMPLOYEE_MANAGE",
                "DEPT_READ", "POSITION_READ",
                "RESIGNATION_REVIEW", "RESIGNATION_EXECUTE", "ATTENDANCE_MANAGE"
        );

        mockMvc.perform(get("/").with(user(hrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("在職年資")))
                .andExpect(content().string(containsString("quota-ring-card")))
                .andExpect(content().string(containsString("sharedShiftSlot")))
                .andExpect(content().string(containsString("sharedLeaveSummarySlot")))
                .andExpect(content().string(containsString("sharedCalendarSlot")))
                .andExpect(content().string(containsString("sharedTodoSlot")))
                .andExpect(content().string(containsString("sidebarToggleBtn")))
                .andExpect(content().string(containsString("人力資源部 · 人事與考勤專員")))
                .andExpect(content().string(containsString("sidebar-logout-btn")))
                .andExpect(content().string(not(containsString("workspace-switch-bar"))))
                .andExpect(content().string(not(containsString("標準日班"))))
                .andExpect(content().string(not(containsString("bi-box-arrow-right"))))
                .andExpect(content().string(not(containsString("bi-camera me-2"))))
                .andExpect(content().string(not(containsString("theme-admin-obsidian"))));

        mockMvc.perform(get("/api/common/calendar/events")
                        .param("start", "2026-01-01")
                        .param("end", "2026-12-31")
                        .with(user(hrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string("[]"));

        mockMvc.perform(get("/employee/employees").with(user(hrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("orgChartSearchInput")))
                .andExpect(content().string(containsString("orgTreeCanvas")))
                .andExpect(content().string(containsString("id=\"empModal\"")))
                .andExpect(content().string(not(containsString("本月職務異動"))))
                .andExpect(content().string(not(containsString("theme-admin-obsidian"))));

        HrmsUserDetails hrMgrPrincipal = buildPrincipal(
                9L, 1L, "20220502090000005", "許雅筑",
                Set.of("人事主管"),
                Map.of(
                        "DEPT_READ", DataScope.ALL,
                        "DEPT_MANAGE", DataScope.ALL,
                        "POSITION_READ", DataScope.ALL,
                        "POSITION_MANAGE", DataScope.ALL,
                        "EMPLOYEE_READ", DataScope.ALL,
                        "HR_ANALYTICS_READ", DataScope.ALL
                ),
                "ROLE_HR_MANAGER", "DEPT_READ", "DEPT_MANAGE",
                "POSITION_READ", "POSITION_MANAGE", "EMPLOYEE_READ", "HR_ANALYTICS_READ"
        );
        mockMvc.perform(get("/employee/employees").with(user(hrMgrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("本月職務異動")))
                .andExpect(content().string(containsString("查看異動總表")))
                .andExpect(content().string(not(containsString("在冊正職人員佔比"))))
                .andExpect(content().string(not(containsString("id=\"empModal\""))));

        mockMvc.perform(get("/employee/departments").with(user(hrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("新增部門"))))
                .andExpect(content().string(not(containsString("裁撤部門"))));
        mockMvc.perform(get("/employee/positions").with(user(hrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("新增職位"))))
                .andExpect(content().string(not(containsString("停用職位"))));
        mockMvc.perform(get("/employee/departments").with(user(hrMgrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("新增部門")));
        mockMvc.perform(get("/employee/positions").with(user(hrMgrPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("新增職位")));
        mockMvc.perform(get("/employee/profile").with(user(hrPrincipal))).andExpect(status().isOk());
        mockMvc.perform(get("/employee/resignations").with(user(hrPrincipal))).andExpect(status().isOk());

        HrmsUserDetails empPrincipal = buildPrincipal(
                5L, 3L, "20250210090000003", "王小明",
                Set.of("一般職員"),
                Map.of("EMPLOYEE_READ", DataScope.SELF, "ATTENDANCE_READ", DataScope.SELF,
                        "LEAVE_APPLY", DataScope.SELF, "SALARY_READ", DataScope.SELF),
                "ROLE_EMPLOYEE", "EMPLOYEE_READ", "ATTENDANCE_READ", "LEAVE_APPLY", "SALARY_READ"
        );
        mockMvc.perform(get("/").with(user(empPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("一般職員")))
                .andExpect(content().string(containsString("notificationCenterBtn")))
                .andExpect(content().string(containsString("自訂捷徑")))
                .andExpect(content().string(containsString("emp-avatar-topbar")))
                .andExpect(content().string(containsString("在職年資")))
                .andExpect(content().string(containsString("sharedShiftSlot")))
                .andExpect(content().string(containsString("sharedLeaveSummarySlot")))
                .andExpect(content().string(containsString("個人剩餘假別與可用天數（時數）")))
                .andExpect(content().string(not(containsString("特別休假"))))
                .andExpect(content().string(not(containsString("假單與加班簽核"))));

        when(employeeService.findVisibleEmployees()).thenReturn(List.of(regEmp));
        mockMvc.perform(get("/employee/employees").with(user(empPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"empModal\""))))
                .andExpect(content().string(not(containsString("林雅婷"))));
    }

    @Test
    void adminConsoleAndGovernancePagesRenderDarkObsidianSidebarTheme() throws Exception {
        when(notificationCenterService.buildNotificationsForCurrentUser(any())).thenReturn(List.of());
        when(accountAdminService.findAllAccounts()).thenReturn(List.of());
        when(rolePermissionService.findAllRoleMatrices()).thenReturn(List.of());
        when(rolePermissionService.findActivePermissions()).thenReturn(List.of());
        when(sensitivePermissionService.findAllRequests()).thenReturn(List.of());
        when(sensitivePermissionService.findPendingOrApprovedRequests()).thenReturn(List.of());
        when(auditLogQueryService.findRecentLogs()).thenReturn(List.of());
        when(auditLogQueryService.searchLogs(any(), any(), any())).thenReturn(List.of());

        HrmsUserDetails adminPrincipal = buildPrincipal(
                1L, null, "admin", "系統管理員",
                Set.of("資訊／MIS（系統管理員）"),
                Map.of("USER_READ", DataScope.ALL, "USER_MANAGE", DataScope.ALL,
                        "ROLE_READ", DataScope.ALL, "ROLE_MANAGE", DataScope.ALL),
                "ROLE_SYS_ADMIN", "USER_READ", "USER_MANAGE", "ROLE_READ", "ROLE_MANAGE"
        );

        for (String path : List.of("/admin", "/admin/users", "/admin/roles", "/admin/sensitive-requests", "/admin/audit-logs")) {
            mockMvc.perform(get(path).with(user(adminPrincipal)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("theme-admin-obsidian")))
                    .andExpect(content().string(containsString("admin-console-sidebar")))
                    .andExpect(content().string(containsString("ON-PREMISES · 管理中心")));
        }
    }

    private EmployeeSummaryDto sampleEmployee(Long id, String no, String name, String dept, String pos, LocalDate hireDate) {
        return new EmployeeSummaryDto(
                id, no, name, "FEMALE", "女", "test@eeit-hrms.local", "0912-345-678",
                10L, "HR", dept, 20L, "SPEC", pos, null, null,
                hireDate, null, "CARD-001", "ACTIVE", "正職", "badge-soft-success",
                null, "家屬", "配偶", "0900-111-222"
        );
    }

    private HrmsUserDetails buildPrincipal(Long userId,
                                           Long empId,
                                           String username,
                                           String displayName,
                                           Set<String> roleNames,
                                           Map<String, DataScope> scopes,
                                           String... authCodes) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        for (String code : authCodes) {
            authorities.add(new SimpleGrantedAuthority(code));
        }
        when(userAccountRepository.findSecuritySnapshotById(userId))
                .thenReturn(List.<Object[]>of(new Object[]{Boolean.TRUE, Boolean.FALSE, 1}));

        return new HrmsUserDetails(
                userId, empId, username, "hash", displayName,
                true, true, 1, false, roleNames, scopes, authorities
        );
    }
}
