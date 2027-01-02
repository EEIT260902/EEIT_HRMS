package com.eeit.hrms;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.common.service.NotificationCenterService;
import com.eeit.hrms.employee.dto.EmployeeSaveRequest;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.JobHistoryDto;
import com.eeit.hrms.employee.dto.OnboardingOfferCommand;
import com.eeit.hrms.employee.dto.ResignationDto;
import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.Position;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeJobHistoryRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.employee.service.DepartmentService;
import com.eeit.hrms.employee.service.EmployeeOnboardingService;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.employee.service.EmployeeService;
import com.eeit.hrms.employee.service.ResignationService;
import com.eeit.hrms.security.entity.AuditLog;
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.repository.AuditLogRepository;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.service.AuditLogQueryService;
import com.eeit.hrms.security.service.DynamicKeyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ModuleAIntegrationTests {

    private static final String HR_NO = "20240301090000001";
    private static final String MGR_NO = "20230715090000002";
    private static final String EMP_NO = "20250210090000003";
    private static final String DIR_NO = "20220315090000004";
    private static final String HRMGR_NO = "20220502090000005";
    private static final String FIN_NO = "20240812090000009";
    private static final String GM_NO = "20210104090000010";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private DepartmentService departmentService;

    @Autowired
    private NotificationCenterService notificationCenterService;

    @Autowired
    private AuditLogQueryService auditLogQueryService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private EmployeeJobHistoryRepository jobHistoryRepository;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeQueryService employeeQueryService;

    @Autowired
    private EmployeeOnboardingService employeeOnboardingService;

    @Autowired
    private ResignationService resignationService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private DynamicKeyService dynamicKeyService;

    @Test
    void adminCannotAccessPayrollAndRenders403() throws Exception {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        assertThat(admin.getAuthorities())
                .extracting("authority")
                .doesNotContain("SALARY_READ", "SALARY_MANAGE");

        mockMvc.perform(get("/payroll/slips").with(user(admin)))
                .andExpect(status().isForbidden());
    }

    @Test
    void allModuleAPagesRenderWithoutLazyException() throws Exception {
        UserDetails hr = userDetailsService.loadUserByUsername(HR_NO);
        UserDetails hrMgr = userDetailsService.loadUserByUsername(HRMGR_NO);
        UserDetails admin = userDetailsService.loadUserByUsername("admin");

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("login-card")))
                .andExpect(content().string(not(containsString("quick-chip"))));
        mockMvc.perform(get("/admin/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin-portal-body")))
                .andExpect(content().string(containsString("admin-login-card")))
                .andExpect(content().string(not(containsString("quick-chip"))));
        mockMvc.perform(get("/").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("在職年資")))
                .andExpect(content().string(containsString("sharedShiftSlot")))
                .andExpect(content().string(containsString("sharedLeaveSummarySlot")))
                .andExpect(content().string(containsString("sharedCalendarSlot")))
                .andExpect(content().string(containsString("sharedTodoSlot")))
                .andExpect(content().string(containsString("quota-ring-card")))
                .andExpect(content().string(containsString("changePasswordModal")))
                .andExpect(content().string(containsString("sidebarToggleBtn")))
                .andExpect(content().string(containsString("sidebar-logout-btn")))
                .andExpect(content().string(not(containsString("workspace-switch-bar"))))
                .andExpect(content().string(not(containsString("標準日班"))))
                .andExpect(content().string(not(containsString("bi-box-arrow-right"))))
                .andExpect(content().string(not(containsString("bi-camera me-2"))));
        mockMvc.perform(get("/api/common/calendar/events").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string("[]"));
        mockMvc.perform(get("/employee/departments").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("部門清單")))
                .andExpect(content().string(not(containsString("新增部門"))))
                .andExpect(content().string(not(containsString("裁撤部門"))));
        mockMvc.perform(get("/employee/positions").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("職位清單")))
                .andExpect(content().string(not(containsString("新增職位"))))
                .andExpect(content().string(not(containsString("停用職位"))));
        mockMvc.perform(get("/employee/departments").with(user(hrMgr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("新增部門")))
                .andExpect(content().string(containsString("裁撤部門")));
        mockMvc.perform(get("/employee/positions").with(user(hrMgr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("新增職位")))
                .andExpect(content().string(containsString("停用職位")));

        mockMvc.perform(get("/employee/employees").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("orgChartSearchInput")))
                .andExpect(content().string(containsString("orgTreeCanvas")))
                .andExpect(content().string(containsString("paneHistories")))
                .andExpect(content().string(containsString("批次匯入")))
                .andExpect(content().string(containsString("職務調動")))
                .andExpect(content().string(containsString("id=\"empModal\"")))
                .andExpect(content().string(not(containsString("在冊人力任職狀態組成"))))
                .andExpect(content().string(not(containsString("本月職務異動"))))
                .andExpect(content().string(not(containsString("門禁卡"))))
                .andExpect(content().string(not(containsString("時間戳"))))
                .andExpect(content().string(not(containsString("公司電子郵件"))))
                .andExpect(content().string(not(containsString("theme-admin-obsidian"))));

        mockMvc.perform(get("/employee/employees").with(user(hrMgr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("在冊人力任職狀態組成")))
                .andExpect(content().string(containsString("本月職務異動")))
                .andExpect(content().string(containsString("查看異動總表")))
                .andExpect(content().string(containsString("各部門在冊人力配置")))
                .andExpect(content().string(not(containsString("在冊正職人員佔比"))))
                .andExpect(content().string(not(containsString("id=\"empModal\""))));
        mockMvc.perform(get("/employee/profile").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("儲存變更")));
        mockMvc.perform(get("/employee/resignations").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("送出申請")));
        mockMvc.perform(get("/admin").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-admin-obsidian")))
                .andExpect(content().string(containsString("admin-console-sidebar")))
                .andExpect(content().string(containsString("系統與資安總覽")));
        mockMvc.perform(get("/admin/users").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-admin-obsidian")))
                .andExpect(content().string(containsString("指派角色")))
                .andExpect(content().string(containsString("配置權限")))
                .andExpect(content().string(containsString("停用帳號")));
        mockMvc.perform(get("/admin/roles").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-admin-obsidian")))
                .andExpect(content().string(containsString("配置權限")))
                .andExpect(content().string(not(containsString("預設角色"))));
        mockMvc.perform(get("/admin/sensitive-requests").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-admin-obsidian")));
        mockMvc.perform(get("/admin/audit-logs").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-admin-obsidian")));

        UserDetails emp = userDetailsService.loadUserByUsername(EMP_NO);
        mockMvc.perform(get("/").with(user(emp)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("一般職員")))
                .andExpect(content().string(containsString("notificationCenterBtn")))
                .andExpect(content().string(containsString("通知中心")))
                .andExpect(content().string(containsString("自訂捷徑")))
                .andExpect(content().string(containsString("emp-avatar-topbar")))
                .andExpect(content().string(containsString("在職年資")))
                .andExpect(content().string(containsString("sharedShiftSlot")))
                .andExpect(content().string(containsString("sharedLeaveSummarySlot")))
                .andExpect(content().string(containsString("sharedCalendarSlot")))
                .andExpect(content().string(containsString("sharedTodoSlot")))
                .andExpect(content().string(containsString("個人剩餘假別與可用天數（時數）")))
                .andExpect(content().string(not(containsString("假單與加班簽核"))))
                .andExpect(content().string(not(containsString("在冊同仁人數"))));

        UserDetails dir = userDetailsService.loadUserByUsername(DIR_NO);
        mockMvc.perform(get("/").with(user(dir)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("假單與加班簽核")));
        mockMvc.perform(get("/employee/departments").with(user(dir)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("部門清單")))
                .andExpect(content().string(not(containsString("新增部門"))))
                .andExpect(content().string(not(containsString("裁撤部門"))));
        mockMvc.perform(get("/employee/positions").with(user(dir)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("職位清單")))
                .andExpect(content().string(not(containsString("新增職位"))))
                .andExpect(content().string(not(containsString("停用職位"))));
        mockMvc.perform(get("/employee/employees").with(user(emp)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("個人任職資料")))
                .andExpect(content().string(containsString("個人職務異動紀錄")))
                .andExpect(content().string(not(containsString("id=\"empModal\""))))
                .andExpect(content().string(not(containsString("許雅筑"))))
                .andExpect(content().string(not(containsString("在冊人力任職狀態組成"))));
    }

    @Test
    void separatedEmployeeAndAdminPortalsRejectCrossLogin() throws Exception {

        MvcResult adminOnEmpPortal = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "Password@123")
                        .param("portalType", "EMPLOYEE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andReturn();

        MockHttpSession rejectedAdminSession = (MockHttpSession) adminOnEmpPortal.getRequest().getSession(false);
        if (rejectedAdminSession != null) {
            mockMvc.perform(get("/admin/users").session(rejectedAdminSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/admin/login"));
        }

        MvcResult empOnAdminPortal = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", EMP_NO)
                        .param("password", "Password@123")
                        .param("portalType", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login?error=true"))
                .andReturn();

        MockHttpSession rejectedEmpSession = (MockHttpSession) empOnAdminPortal.getRequest().getSession(false);
        if (rejectedEmpSession != null) {
            mockMvc.perform(get("/").session(rejectedEmpSession))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "Password@123")
                        .param("portalType", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void sessionVersionFilterKicksOutWhenSecurityVersionChanges() throws Exception {
        MvcResult loginResult = mockMvc.perform(formLogin("/login")
                        .user(EMP_NO)
                        .password("Password@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk());

        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();
        int originalVersion = empAcc.getSecurityVersion();
        empAcc.bumpSecurityVersion();
        userAccountRepository.saveAndFlush(empAcc);

        try {

            mockMvc.perform(get("/").session(session))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?expired=true"));
        } finally {
            empAcc.setSecurityVersion(originalVersion);
            userAccountRepository.saveAndFlush(empAcc);
        }
    }

    @Test
    @Transactional
    void perUserCustomPermissionRequiresOneTimeDynamicKeyAndTakesEffect() throws Exception {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        UserAccount adminAcc = userAccountRepository.findByUsernameWithEmployee("admin").orElseThrow();
        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();
        Permission deptRead = permissionRepository.findByPermissionCodeIgnoreCase("DEPT_READ").orElseThrow();

        String grantJson = """
                {
                  "permissionId": %d,
                  "dataScope": "ALL",
                  "validUntil": "%s",
                  "reason": "專案支援期間開放檢視部門清單"
                }
                """.formatted(deptRead.getPermissionId(), LocalDateTime.now().plusDays(14).withNano(0));

        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isBadRequest());

        String key1 = dynamicKeyService.generateKey(adminAcc.getUserId(), "授予個人權限").dynamicKey();
        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", key1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isOk());

        UserDetails updatedEmp = userDetailsService.loadUserByUsername(EMP_NO);
        assertThat(updatedEmp.getAuthorities())
                .extracting("authority")
                .contains("DEPT_READ");

        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", key1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isBadRequest());

        Long grantId = mockMvc.perform(get("/api/admin/users/" + empAcc.getUserId() + "/permissions")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .transform(body -> {
                    int idx = body.indexOf("\"grantId\":");
                    int comma = body.indexOf(",", idx);
                    return Long.parseLong(body.substring(idx + 10, comma).trim());
                });

        String key2 = dynamicKeyService.generateKey(adminAcc.getUserId(), "移除個人權限").dynamicKey();
        mockMvc.perform(delete("/api/admin/users/" + empAcc.getUserId() + "/grants/" + grantId)
                        .with(user(admin))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", key2))
                .andExpect(status().isOk());

        UserDetails afterRevokeEmp = userDetailsService.loadUserByUsername(EMP_NO);
        assertThat(afterRevokeEmp.getAuthorities())
                .extracting("authority")
                .doesNotContain("DEPT_READ");
    }

    @Test
    @Transactional
    void extendedEmploymentStatusesAndAvatarUploadDeleteWork() throws Exception {
        UserDetails hr = userDetailsService.loadUserByUsername(HR_NO);
        Department itDept = departmentRepository.findByDepartmentCodeIgnoreCase("IT").orElseThrow();
        Position staffPos = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();

        for (String status : java.util.List.of(
                "PENDING_ONBOARD", "PROBATION", "ACTIVE", "CONTRACT",
                "PART_TIME", "INTERN", "ON_LEAVE", "SUSPENDED", "RESIGNING")) {
            String mailPrefix = "st_" + status.substring(0, Math.min(8, status.length())).toLowerCase();
            var created = employeeService.createEmployee(new EmployeeSaveRequest(
                    null, "狀態測試員", mailPrefix + "@eeit-hrms.local", "0912-111-222",
                    itDept.getDepartmentId(), staffPos.getPositionId(), null,
                    LocalDate.now(), null, status,
                    null, null, null, null, null, null,
                    false, null, null
            ));
            assertThat(created.employeeNo()).matches("^\\d{17}$");
            assertThat(created.employmentStatus()).isEqualTo(status);
            assertThat(created.employmentStatusLabel()).isEqualTo(EmploymentStatus.labelOf(status));
        }

        byte[] tinyPng = java.util.Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", tinyPng);

        mockMvc.perform(multipart("/api/common/avatar/me")
                        .file(file)
                        .with(user(hr))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/uploads/avatars/")));

        mockMvc.perform(delete("/api/common/avatar/me")
                        .with(user(hr))
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void departmentDisableProtectionAndCircularManagerGuardWork() {
        Department itDept = departmentRepository.findByDepartmentCodeIgnoreCase("IT").orElseThrow();

        assertThatThrownBy(() -> departmentService.toggleActive(itDept.getDepartmentId(), false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("在職同仁");

        Employee mgr = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "20230715090000002".equals(e.getEmployeeNo())).findFirst().orElseThrow();
        Employee sub = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "20250210090000003".equals(e.getEmployeeNo())).findFirst().orElseThrow();

        assertThatThrownBy(() -> employeeService.resolveAndValidateManager(mgr.getEmployeeId(), sub.getEmployeeId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("循環");

        assertThatThrownBy(() -> employeeService.resolveAndValidateManager(mgr.getEmployeeId(), mgr.getEmployeeId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("本人");
    }

    @Test
    @Transactional
    void crossModuleContractsJobHistoryAndTwoStageResignationWork() {

        var emp03 = employeeQueryService.findActiveByCardUid("CARD-IT-0003").orElseThrow();
        assertThat(emp03.gender()).isEqualTo("MALE");
        assertThat(emp03.genderLabel()).isEqualTo("男");
        assertThat(emp03.isMale()).isTrue();
        assertThat(employeeQueryService.findActiveColleaguesByDepartment(emp03.departmentId())).hasSizeGreaterThanOrEqualTo(3);
        var chain = employeeQueryService.findApprovalChain(emp03.employeeId());
        assertThat(chain).extracting("employeeNo")
                .containsExactly("20230715090000002", "20220315090000004", "20210104090000010");
        Employee mgr = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "20230715090000002".equals(e.getEmployeeNo())).findFirst().orElseThrow();
        assertThat(employeeQueryService.findDirectReportsByManagerId(mgr.getEmployeeId())).hasSize(1);
        assertThat(employeeQueryService.findActiveDepartments()).isNotEmpty();
        assertThat(employeeQueryService.findActivePositions()).isNotEmpty();

        Department hrDept = departmentRepository.findByDepartmentCodeIgnoreCase("HR").orElseThrow();
        Position staffPos = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();

        Long newEmpId = employeeOnboardingService.createFromOffer(new OnboardingOfferCommand(
                "20261229090009901",
                "測試新進人員",
                "newhire9901@eeit-hrms.local",
                "0911-000-999",
                hrDept.getDepartmentId(),
                staffPos.getPositionId(),
                mgr.getEmployeeId(),
                LocalDate.now(),
                "CARD-TEST-9901",
                "PROBATION",
                "emp9901",
                "Password@123"
        ));
        assertThat(newEmpId).isNotNull();
        assertThat(userAccountRepository.findByEmployee_EmployeeId(newEmpId)).isPresent();

        Department finDept = departmentRepository.findByDepartmentCodeIgnoreCase("FIN").orElseThrow();
        employeeService.updateEmployee(newEmpId, new EmployeeSaveRequest(
                "20261229090009901", "測試新進人員", "newhire9901@eeit-hrms.local", "0911-000-999",
                finDept.getDepartmentId(), staffPos.getPositionId(), mgr.getEmployeeId(),
                LocalDate.now(), "CARD-TEST-9901", "ACTIVE",
                null, null, null,
                "TRANSFER", LocalDate.now(), "測試跨部門調動",
                false, null, null
        ));
        assertThat(jobHistoryRepository.findByEmployeeIdWithDetails(newEmpId))
                .extracting("changeType")
                .contains("HIRE", "TRANSFER");

        assertThatThrownBy(() -> employeeService.updateEmployee(newEmpId, new EmployeeSaveRequest(
                "20261229090009999", "測試新進人員", "newhire9901@eeit-hrms.local", "0911-000-999",
                finDept.getDepartmentId(), staffPos.getPositionId(), mgr.getEmployeeId(),
                LocalDate.now(), null, "ACTIVE",
                null, null, null, null, null, null,
                false, null, null
        ))).isInstanceOf(BusinessException.class)
                .hasMessageContaining("員工編號");

        assertThatThrownBy(() -> employeeService.updateEmployee(newEmpId, new EmployeeSaveRequest(
                "20261229090009901", "測試新進人員", "newhire9901@eeit-hrms.local", "0911-000-999",
                finDept.getDepartmentId(), staffPos.getPositionId(), mgr.getEmployeeId(),
                LocalDate.now().minusDays(30), null, "ACTIVE",
                null, null, null, null, null, null,
                false, null, null
        ))).isInstanceOf(BusinessException.class)
                .hasMessageContaining("到職日期");

        UserDetails newEmpPrincipal = userDetailsService.loadUserByUsername("20261229090009901");
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        newEmpPrincipal, null, newEmpPrincipal.getAuthorities()));

        ResignationDto submitted = resignationService.submitMyResignation(new ResignationDto.SubmitRequest(
                "VOLUNTARY", LocalDate.now().plusDays(10), "測試生涯規劃", "文件已交接"
        ));
        assertThat(submitted.status()).isEqualTo("PENDING");

        UserDetails mgrPrincipal = userDetailsService.loadUserByUsername(MGR_NO);
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        mgrPrincipal, null, mgrPrincipal.getAuthorities()));

        ResignationDto approved = resignationService.reviewResignation(
                submitted.requestId(), new ResignationDto.ReviewRequest("APPROVED", "同意離職"));
        assertThat(approved.status()).isEqualTo("APPROVED");
        assertThat(employeeRepository.findById(newEmpId).orElseThrow().getEmploymentStatus())
                .isEqualTo("RESIGNING");
        assertThat(employeeQueryService.findActiveByCardUid("CARD-TEST-9901")).isPresent();

        UserDetails hrPrincipal = userDetailsService.loadUserByUsername(HR_NO);
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        hrPrincipal, null, hrPrincipal.getAuthorities()));

        UserAccount accBefore = userAccountRepository.findByEmployee_EmployeeId(newEmpId).orElseThrow();
        int verBefore = accBefore.getSecurityVersion();

        ResignationDto completed = resignationService.executeTermination(
                submitted.requestId(), new ResignationDto.ExecuteTerminationRequest(LocalDate.now()));
        assertThat(completed.status()).isEqualTo("COMPLETED");

        Employee terminatedEmp = employeeRepository.findById(newEmpId).orElseThrow();
        assertThat(terminatedEmp.getEmploymentStatus()).isEqualTo("TERMINATED");
        assertThat(terminatedEmp.getTerminationDate()).isNotNull();
        assertThat(terminatedEmp.getCardUid()).isNull();

        UserAccount accAfter = userAccountRepository.findByEmployee_EmployeeId(newEmpId).orElseThrow();
        assertThat(accAfter.getIsActive()).isFalse();
        assertThat(accAfter.getSecurityVersion()).isEqualTo(verBefore + 1);
    }

    @Test
    @Transactional
    void millisecondEmployeeNoPreviewCsvImportAndSelfPasswordChangeWork() throws Exception {
        UserDetails hr = userDetailsService.loadUserByUsername(HR_NO);
        Department itDept = departmentRepository.findByDepartmentCodeIgnoreCase("IT").orElseThrow();

        String previewBody = mockMvc.perform(get("/api/employee/employees/preview-no")
                        .param("departmentId", String.valueOf(itDept.getDepartmentId()))
                        .with(user(hr)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(previewBody).containsPattern("\"employeeNo\":\"\\d{17}\"");

        Position staffPosForGuard = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();
        assertThatThrownBy(() -> employeeService.createEmployee(new EmployeeSaveRequest(
                "IT20261229000000001", "英文工號攔截測試", "alpha.no.test@eeit-hrms.local", "0911-333-444",
                itDept.getDepartmentId(), staffPosForGuard.getPositionId(), null,
                LocalDate.now(), null, "ACTIVE",
                null, null, null, null, null, null,
                false, null, null
        ))).isInstanceOf(BusinessException.class)
                .hasMessageContaining("純數字");

        mockMvc.perform(get("/api/employee/employees/import-template").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("departmentCode,positionCode")));

        String csvContent = "\uFEFFfullName,email,phone,departmentCode,positionCode,hireDate,employmentStatus,cardUid,employeeNo\r\n"
                + "批次匯入測試員,csv.import.test@eeit-hrms.local,0933-888-999,IT,STAFF,2026-12-28,PROBATION,CARD-CSV-9988,\r\n";
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "import.csv", "text/csv", csvContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/employee/employees/import-csv")
                        .file(csvFile)
                        .param("createAccounts", "true")
                        .with(user(hr))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"importedCount\":1")));

        Employee imported = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "csv.import.test@eeit-hrms.local".equalsIgnoreCase(e.getEmail()))
                .findFirst()
                .orElseThrow();
        assertThat(imported.getEmployeeNo()).matches("^\\d{17}$");
        UserAccount importedAcc = userAccountRepository.findByEmployee_EmployeeId(imported.getEmployeeId()).orElseThrow();
        assertThat(importedAcc.getUsername()).isEqualTo(imported.getEmployeeNo());
        assertThat(importedAcc.getMustChangePassword()).isTrue();

        UserDetails importedUser = userDetailsService.loadUserByUsername(imported.getEmployeeNo());
        mockMvc.perform(get("/employee/employees").with(user(importedUser)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("cpForceNotice")))
                .andExpect(content().string(containsString("data-force-change=\"true\"")));

        UserAccount empBefore = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();
        empBefore.setMustChangePassword(true);
        userAccountRepository.saveAndFlush(empBefore);
        UserDetails emp = userDetailsService.loadUserByUsername(EMP_NO);
        int verBefore = empBefore.getSecurityVersion();

        mockMvc.perform(post("/api/common/password/change")
                        .with(user(emp))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"WrongPassword","newPassword":"NewPassword@123","confirmPassword":"NewPassword@123"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/common/password/change")
                        .with(user(emp))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Password@123","newPassword":"NewPassword@123","confirmPassword":"NewPassword@123"}
                                """))
                .andExpect(status().isOk());

        UserAccount empAfter = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();
        assertThat(empAfter.getSecurityVersion()).isEqualTo(verBefore + 1);
        assertThat(empAfter.getMustChangePassword()).isFalse();
    }

    @Test
    @Transactional
    void sensitivePermissionFourEyesDualApprovalAndDynamicKeyExecutionWork() throws Exception {
        UserDetails admin1 = userDetailsService.loadUserByUsername("admin");
        UserDetails admin2 = userDetailsService.loadUserByUsername("admin2");
        UserAccount admin2Acc = userAccountRepository.findByUsernameWithEmployee("admin2").orElseThrow();
        UserAccount targetAcc = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();
        Permission sensitivePerm = permissionRepository.findByPermissionCodeIgnoreCase("USER_MANAGE").orElseThrow();

        String submitBody = mockMvc.perform(post("/api/admin/sensitive-requests")
                        .with(user(admin1))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetUserId": %d,
                                  "permissionId": %d,
                                  "dataScope": "ALL",
                                  "validDays": 14,
                                  "reason": "四眼原則整合測試申請"
                                }
                                """.formatted(targetAcc.getUserId(), sensitivePerm.getPermissionId())))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long requestId = submitBody.transform(b -> {
            int idx = b.indexOf("\"requestId\":");
            int comma = b.indexOf(",", idx);
            return Long.parseLong(b.substring(idx + 12, comma).trim());
        });

        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/review")
                        .with(user(admin1))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED","comment":"嘗試自己核准"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/review")
                        .with(user(admin2))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED","comment":"第二人覆核通過"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"APPROVED\"")));

        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/execute")
                        .with(user(admin2))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        String dKey = dynamicKeyService.generateKey(admin2Acc.getUserId(), "執行敏感權限申請 #" + requestId).dynamicKey();
        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/execute")
                        .with(user(admin2))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", dKey))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"EXECUTED\"")));

        UserDetails refreshedTarget = userDetailsService.loadUserByUsername(EMP_NO);
        assertThat(refreshedTarget.getAuthorities())
                .extracting("authority")
                .contains("USER_MANAGE");
    }

    @Test
    @Transactional
    void codeReviewGuardsRoleMutexIdorEmergencyContactAndPastResignationDateWork() throws Exception {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        UserAccount adminAcc = userAccountRepository.findByUsernameWithEmployee("admin").orElseThrow();
        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee(EMP_NO).orElseThrow();

        Long sysAdminRoleId = permissionRepository.findAll().stream().findFirst().map(p -> 1L).orElse(1L);
        var allRolesBody = mockMvc.perform(get("/api/admin/roles").with(user(admin)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        if (allRolesBody.contains("\"PAYROLL\"")) {
            int pIdx = allRolesBody.indexOf("\"roleCode\":\"PAYROLL\"");
            String before = allRolesBody.substring(Math.max(0, pIdx - 40), pIdx);
            int idIdx = before.lastIndexOf("\"roleId\":");
            Long payrollRoleId = Long.parseLong(before.substring(idIdx + 9, before.indexOf(",", idIdx)).trim());

            int sIdx = allRolesBody.indexOf("\"roleCode\":\"SYS_ADMIN\"");
            String sBefore = allRolesBody.substring(Math.max(0, sIdx - 40), sIdx);
            int sIdIdx = sBefore.lastIndexOf("\"roleId\":");
            sysAdminRoleId = Long.parseLong(sBefore.substring(sIdIdx + 9, sBefore.indexOf(",", sIdIdx)).trim());

            String dKey = dynamicKeyService.generateKey(adminAcc.getUserId(), "測試互斥角色攔截").dynamicKey();
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .put("/api/admin/users/" + empAcc.getUserId() + "/roles")
                            .with(user(admin))
                            .with(csrf())
                            .header("X-Dynamic-Auth-Key", dKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"roleIds\":[" + sysAdminRoleId + "," + payrollRoleId + "]}"))
                    .andExpect(status().isBadRequest());
        }

        UserDetails mgr = userDetailsService.loadUserByUsername(MGR_NO);
        Employee hrEmp = employeeRepository.findAllWithDetails().stream()
                .filter(e -> HR_NO.equals(e.getEmployeeNo())).findFirst().orElseThrow();
        mockMvc.perform(get("/api/employee/employees/" + hrEmp.getEmployeeId()).with(user(mgr)))
                .andExpect(status().isForbidden());

        UserDetails emp = userDetailsService.loadUserByUsername(EMP_NO);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/employee/profile")
                        .with(user(emp))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"0912-345-678","emergencyContactName":"王爸爸","emergencyContactRelation":"父子","emergencyContactPhone":""}
                                """))
                .andExpect(status().isBadRequest());

        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        emp, null, emp.getAuthorities()));
        assertThatThrownBy(() -> resignationService.submitMyResignation(
                new ResignationDto.SubmitRequest("VOLUNTARY", LocalDate.now().minusDays(1), "測試過去日期", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("今日");
    }

    @Test
    @Transactional
    void bindEmployeeToExistingAccountWorks() throws Exception {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        Department hrDept = departmentRepository.findByDepartmentCodeIgnoreCase("HR").orElseThrow();
        Position staffPos = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();

        var createdEmp = employeeService.createEmployee(new EmployeeSaveRequest(
                null, "補綁測試員", "bind.test01@eeit-hrms.local", "0911-222-333",
                hrDept.getDepartmentId(), staffPos.getPositionId(), null,
                LocalDate.now(), null, "ACTIVE",
                null, null, null, null, null, null,
                false, null, null
        ));
        assertThat(createdEmp.employeeNo()).matches("^\\d{17}$");

        var recRole = permissionRepository.findAll();
        String rolesJson = mockMvc.perform(get("/api/admin/roles").with(user(admin)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(rolesJson).contains("\"RECRUITER\"", "\"PAYROLL\"", "\"HR_MANAGER\"",
                "\"SECOND_LEVEL_MGR\"", "\"GENERAL_AFFAIRS\"", "\"FINANCE\"", "\"GENERAL_MANAGER\"");
        assertThat(rolesJson).doesNotContain("\"ACTING_DEPUTY\"", "\"INTERVIEWER\"", "\"FINANCE_GM\"");

        UserDetails fin = userDetailsService.loadUserByUsername(FIN_NO);
        assertThat(fin.getAuthorities()).extracting("authority").doesNotContain("LEAVE_APPROVE");
        UserDetails gm = userDetailsService.loadUserByUsername(GM_NO);
        assertThat(gm.getAuthorities()).extracting("authority").contains("LEAVE_APPROVE");

        int rIdx = rolesJson.indexOf("\"roleCode\":\"RECRUITER\"");
        String before = rolesJson.substring(Math.max(0, rIdx - 45), rIdx);
        int idIdx = before.lastIndexOf("\"roleId\":");
        Long recruiterRoleId = Long.parseLong(before.substring(idIdx + 9, before.indexOf(",", idIdx)).trim());

        String createAccRes = mockMvc.perform(post("/api/admin/users")
                        .with(user(admin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"temp_recu01","rawPassword":"Password@123","employeeId":null,"roleIds":[%d]}
                                """.formatted(recruiterRoleId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        int uIdx = createAccRes.indexOf("\"userId\":");
        Long newUserId = Long.parseLong(createAccRes.substring(uIdx + 9, createAccRes.indexOf(",", uIdx)).trim());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/admin/users/" + newUserId + "/employee")
                        .with(user(admin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeId": %d}
                                """.formatted(createdEmp.employeeId())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"employeeId\":" + createdEmp.employeeId())))
                .andExpect(content().string(containsString("\"username\":\"" + createdEmp.employeeNo() + "\"")));
    }

    @Test
    @Transactional
    void analyticsDenominatorAssignedResignationNotificationAndOrgUpdateAuditWork() throws Exception {
        EmployeeSummaryDto activeEmp = new EmployeeSummaryDto(
                101L, "20260101090000101", "在職人員", "MALE", "男", "a1@eeit-hrms.local", "0912345",
                1L, "IT", "資訊研發部", 1L, "SR_ENG", "工程師", null, null,
                LocalDate.now(), null, null, "ACTIVE", "正職", "badge-soft-success",
                null, null, null, null
        );
        EmployeeSummaryDto termEmp = new EmployeeSummaryDto(
                102L, "20260101090000102", "離職人員", "MALE", "男", "a2@eeit-hrms.local", "0912346",
                1L, "IT", "資訊研發部", 1L, "SR_ENG", "工程師", null, null,
                LocalDate.now().minusYears(1), LocalDate.now(), null, "TERMINATED", "離職", "badge-soft-danger",
                null, null, null, null
        );

        var zeroWorkingAnalytics = employeeService.buildAnalytics(java.util.List.of(termEmp), java.util.List.of(), java.util.List.of());
        assertThat(zeroWorkingAnalytics.workingRosterCount()).isZero();
        assertThat(zeroWorkingAnalytics.regularPct()).isZero();
        assertThat(zeroWorkingAnalytics.probationPct()).isZero();
        assertThat(zeroWorkingAnalytics.flexiblePct()).isZero();
        assertThat(zeroWorkingAnalytics.otherPct()).isZero();

        JobHistoryDto monthHire = new JobHistoryDto(
                1L, 101L, "20260101090000101", "在職人員", "HIRE", LocalDate.now(),
                null, "資訊研發部", null, "工程師", null, null, "本月報到", null, LocalDateTime.now()
        );
        JobHistoryDto oldHistory = new JobHistoryDto(
                2L, 102L, "20260101090000102", "離職人員", "TRANSFER", LocalDate.now().minusMonths(2),
                "總務部", "資訊研發部", "專員", "工程師", null, null, "歷史調動", null, LocalDateTime.now()
        );
        var mixedAnalytics = employeeService.buildAnalytics(
                java.util.List.of(activeEmp, termEmp),
                java.util.List.of(),
                java.util.List.of(monthHire, oldHistory)
        );
        assertThat(mixedAnalytics.regularPct()).isEqualTo(100);
        assertThat(mixedAnalytics.otherPct()).isZero();
        assertThat(mixedAnalytics.monthlyChangeCount()).isEqualTo(1L);
        assertThat(mixedAnalytics.monthlyHireCount()).isEqualTo(1L);
        assertThat(mixedAnalytics.totalHistoryCount()).isEqualTo(2L);

        UserDetails empPrincipal = userDetailsService.loadUserByUsername(EMP_NO);
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        empPrincipal, null, empPrincipal.getAuthorities()));
        resignationService.submitMyResignation(new ResignationDto.SubmitRequest(
                "VOLUNTARY", LocalDate.now().plusDays(14), "二級主管範圍通知驗證", null
        ));

        UserDetails dirPrincipal = userDetailsService.loadUserByUsername(DIR_NO);
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        dirPrincipal, null, dirPrincipal.getAuthorities()));
        var dirNotifs = notificationCenterService.buildNotificationsForCurrentUser((CurrentUserPrincipal) dirPrincipal);
        assertThat(dirNotifs).extracting("title").anyMatch(t -> ((String) t).contains("待審核離職申請"));

        AuditLog bindLog = new AuditLog();
        bindLog.setEventCode("USER_BIND_EMPLOYEE");
        bindLog.setModuleCode("SEC");
        bindLog.setResult("SUCCESS");
        bindLog.setChangeSummary("測試帳號關聯人員標籤");
        auditLogRepository.saveAndFlush(bindLog);

        assertThat(auditLogQueryService.searchLogs("SUCCESS", "SEC", "USER_BIND_EMPLOYEE"))
                .extracting("eventLabel")
                .contains("更新帳號關聯人員");
    }

    @Test
    void orgGovernancePermissionsAndUpdateAuditLogsWork() throws Exception {
        UserDetails hr = userDetailsService.loadUserByUsername(HR_NO);
        UserDetails hrMgr = userDetailsService.loadUserByUsername(HRMGR_NO);
        UserDetails gm = userDetailsService.loadUserByUsername(GM_NO);

        assertThat(hr.getAuthorities()).extracting("authority")
                .contains("DEPT_READ", "POSITION_READ")
                .doesNotContain("DEPT_MANAGE", "POSITION_MANAGE");
        assertThat(hrMgr.getAuthorities()).extracting("authority")
                .contains("DEPT_MANAGE", "POSITION_MANAGE");
        assertThat(gm.getAuthorities()).extracting("authority")
                .contains("DEPT_MANAGE", "POSITION_MANAGE");

        Department hrDept = departmentRepository.findByDepartmentCodeIgnoreCase("HR").orElseThrow();
        Position hrPos = positionRepository.findByPositionCodeIgnoreCase("HR_SPEC").orElseThrow();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/employee/departments/" + hrDept.getDepartmentId())
                        .with(user(hr))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"departmentCode":"%s","departmentName":"%s","location":"%s"}
                                """.formatted(hrDept.getDepartmentCode(), hrDept.getDepartmentName(),
                                hrDept.getLocation() != null ? hrDept.getLocation() : "")))
                .andExpect(status().isForbidden());

        long maxAuditIdBefore = auditLogRepository.findTop15ByOrderByCreatedAtDesc().stream()
                .mapToLong(AuditLog::getAuditId)
                .max()
                .orElse(0L);

        try {
            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .put("/api/employee/departments/" + hrDept.getDepartmentId())
                            .with(user(hrMgr))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"departmentCode":"%s","departmentName":"%s","location":"%s"}
                                    """.formatted(hrDept.getDepartmentCode(), hrDept.getDepartmentName(),
                                    hrDept.getLocation() != null ? hrDept.getLocation() : "")))
                    .andExpect(status().isOk());

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .put("/api/employee/positions/" + hrPos.getPositionId())
                            .with(user(hrMgr))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"positionCode":"%s","positionName":"%s","description":"%s"}
                                    """.formatted(hrPos.getPositionCode(), hrPos.getPositionName(),
                                    hrPos.getDescription() != null ? hrPos.getDescription() : "")))
                    .andExpect(status().isOk());

            assertThat(auditLogQueryService.searchLogs("SUCCESS", "EMP", "DEPT_UPDATE"))
                    .extracting("eventLabel")
                    .contains("更新部門資料");
            assertThat(auditLogQueryService.searchLogs("SUCCESS", "EMP", "POSITION_UPDATE"))
                    .extracting("eventLabel")
                    .contains("更新職位資料");
        } finally {
            var testLogs = auditLogRepository.findTop15ByOrderByCreatedAtDesc().stream()
                    .filter(a -> a.getAuditId() > maxAuditIdBefore)
                    .toList();
            if (!testLogs.isEmpty()) {
                auditLogRepository.deleteAll(testLogs);
            }
        }
    }
}
