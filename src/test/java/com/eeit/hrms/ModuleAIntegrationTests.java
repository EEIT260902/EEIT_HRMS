package com.eeit.hrms;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.dto.EmployeeSaveRequest;
import com.eeit.hrms.employee.dto.EmploymentStatus;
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
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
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

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private DepartmentService departmentService;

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
        UserDetails hr = userDetailsService.loadUserByUsername("hr01");
        UserDetails admin = userDetailsService.loadUserByUsername("admin");

        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/login")).andExpect(status().isOk());
        mockMvc.perform(get("/").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("sharedCalendarSlot")))
                .andExpect(content().string(containsString("changePasswordModal")))
                .andExpect(content().string(containsString("sidebarToggleBtn")));
        mockMvc.perform(get("/employee/departments").with(user(hr))).andExpect(status().isOk());
        mockMvc.perform(get("/employee/positions").with(user(hr))).andExpect(status().isOk());
        mockMvc.perform(get("/employee/employees").with(user(hr)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("donut-ring-svg")))
                .andExpect(content().string(containsString("paneHistories")))
                .andExpect(content().string(not(containsString("theme-nordic-cool"))));
        mockMvc.perform(get("/employee/profile").with(user(hr))).andExpect(status().isOk());
        mockMvc.perform(get("/employee/resignations").with(user(hr))).andExpect(status().isOk());
        mockMvc.perform(get("/admin").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-nordic-cool")))
                .andExpect(content().string(containsString("系統與資安總覽")));
        mockMvc.perform(get("/admin/users").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-nordic-cool")));
        mockMvc.perform(get("/admin/roles").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-nordic-cool")));
        mockMvc.perform(get("/admin/sensitive-requests").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-nordic-cool")));
        mockMvc.perform(get("/admin/audit-logs").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("theme-nordic-cool")));
    }

    @Test
    void separatedEmployeeAndAdminPortalsRejectCrossLogin() throws Exception {
        // 1. 系統管理員 admin 嘗試從「一般員工入口」(portalType=EMPLOYEE) 登入 -> 必須拒絕並清除登入態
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

        // 2. 一般員工 emp01 嘗試從「系統管理員專屬入口」(portalType=ADMIN) 登入 -> 必須拒絕並清除登入態
        MvcResult empOnAdminPortal = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "emp01")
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

        // 3. 系統管理員 admin 從「系統管理員專屬入口」(portalType=ADMIN) 登入 -> 成功進入 /admin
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
                        .user("emp01")
                        .password("Password@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        // 正常存取首頁成功
        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk());

        // 模擬後台遞增 security_version + 1
        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();
        int originalVersion = empAcc.getSecurityVersion();
        empAcc.bumpSecurityVersion();
        userAccountRepository.saveAndFlush(empAcc);

        try {
            // 下一次請求必須立即被 SessionVersionFilter 銷毀 Session 並重導向 /login?expired=true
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
        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();
        Permission deptRead = permissionRepository.findByPermissionCodeIgnoreCase("DEPT_READ").orElseThrow();

        String grantJson = """
                {
                  "permissionId": %d,
                  "dataScope": "ALL",
                  "validUntil": "%s",
                  "reason": "專案支援期間開放檢視部門清單"
                }
                """.formatted(deptRead.getPermissionId(), LocalDateTime.now().plusDays(14).withNano(0));

        // 1. 未提供動態授權金鑰時，必須拒絕變更
        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isBadRequest());

        // 2. 核發動態金鑰並授權個人客製權限 -> 成功寫入且載入登入者權限時立即生效
        String key1 = dynamicKeyService.generateKey(adminAcc.getUserId(), "授予個人權限").dynamicKey();
        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", key1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isOk());

        UserDetails updatedEmp = userDetailsService.loadUserByUsername("emp01");
        assertThat(updatedEmp.getAuthorities())
                .extracting("authority")
                .contains("DEPT_READ");

        // 3. 同一把動態金鑰重放使用必須被拒絕（一次性金鑰）
        mockMvc.perform(post("/api/admin/users/" + empAcc.getUserId() + "/grants")
                        .with(user(admin))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", key1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grantJson))
                .andExpect(status().isBadRequest());

        // 4. 重新取得新動態金鑰並移除個人客製權限 -> 權限立即收回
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

        UserDetails afterRevokeEmp = userDetailsService.loadUserByUsername("emp01");
        assertThat(afterRevokeEmp.getAuthorities())
                .extracting("authority")
                .doesNotContain("DEPT_READ");
    }

    @Test
    @Transactional
    void extendedEmploymentStatusesAndAvatarUploadDeleteWork() throws Exception {
        UserDetails hr = userDetailsService.loadUserByUsername("hr01");
        Department itDept = departmentRepository.findByDepartmentCodeIgnoreCase("IT").orElseThrow();
        Position staffPos = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();

        // 驗證擴充後的所有聘僱與在職狀態皆可寫入 SQL Server HRMSDB
        for (String status : java.util.List.of(
                "PENDING_ONBOARD", "PROBATION", "ACTIVE", "CONTRACT",
                "PART_TIME", "INTERN", "ON_LEAVE", "SUSPENDED", "RESIGNING")) {
            String code = "ST_" + status.substring(0, Math.min(8, status.length()));
            var created = employeeService.createEmployee(new EmployeeSaveRequest(
                    code, "狀態測試員", code.toLowerCase() + "@eeit-hrms.local", "0912-111-222",
                    itDept.getDepartmentId(), staffPos.getPositionId(), null,
                    LocalDate.now(), null, status,
                    null, null, null, null, null, null,
                    false, null, null
            ));
            assertThat(created.employmentStatus()).isEqualTo(status);
            assertThat(created.employmentStatusLabel()).isEqualTo(EmploymentStatus.labelOf(status));
        }

        // 驗證個人頭像上傳與移除 API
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

        // 循環主管防呆：EMP0003 (王小明) 的主管為 EMP0002 (陳建宏)，若把陳建宏的主管設為王小明必須攔截
        Employee mgr = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "EMP0002".equals(e.getEmployeeNo())).findFirst().orElseThrow();
        Employee sub = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "EMP0003".equals(e.getEmployeeNo())).findFirst().orElseThrow();

        assertThatThrownBy(() -> employeeService.resolveAndValidateManager(mgr.getEmployeeId(), sub.getEmployeeId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("循環");

        // 指定自己為主管也必須攔截
        assertThatThrownBy(() -> employeeService.resolveAndValidateManager(mgr.getEmployeeId(), mgr.getEmployeeId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("本人");
    }

    @Test
    @Transactional
    void crossModuleContractsJobHistoryAndTwoStageResignationWork() {
        // 1. 測試跨模組查詢契約
        assertThat(employeeQueryService.findActiveByCardUid("CARD-IT-0003")).isPresent();
        Employee mgr = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "EMP0002".equals(e.getEmployeeNo())).findFirst().orElseThrow();
        assertThat(employeeQueryService.findDirectReportsByManagerId(mgr.getEmployeeId())).hasSize(1);
        assertThat(employeeQueryService.findActiveDepartments()).isNotEmpty();
        assertThat(employeeQueryService.findActivePositions()).isNotEmpty();

        // 2. 測試跨模組報到入職契約 (createFromOffer)
        Department hrDept = departmentRepository.findByDepartmentCodeIgnoreCase("HR").orElseThrow();
        Position staffPos = positionRepository.findByPositionCodeIgnoreCase("STAFF").orElseThrow();

        Long newEmpId = employeeOnboardingService.createFromOffer(new OnboardingOfferCommand(
                "EMP9901",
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

        // 3. 測試職務調動同交易寫入異動歷程
        Department finDept = departmentRepository.findByDepartmentCodeIgnoreCase("FIN").orElseThrow();
        employeeService.updateEmployee(newEmpId, new EmployeeSaveRequest(
                "EMP9901", "測試新進人員", "newhire9901@eeit-hrms.local", "0911-000-999",
                finDept.getDepartmentId(), staffPos.getPositionId(), mgr.getEmployeeId(),
                LocalDate.now(), "CARD-TEST-9901", "ACTIVE",
                null, null, null,
                "TRANSFER", LocalDate.now(), "測試跨部門調動",
                false, null, null
        ));
        assertThat(jobHistoryRepository.findByEmployeeIdWithDetails(newEmpId))
                .extracting("changeType")
                .contains("HIRE", "TRANSFER");

        // 4. 測試兩段式離職與原子停權
        UserDetails newEmpPrincipal = userDetailsService.loadUserByUsername("emp9901");
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        newEmpPrincipal, null, newEmpPrincipal.getAuthorities()));

        ResignationDto submitted = resignationService.submitMyResignation(new ResignationDto.SubmitRequest(
                "VOLUNTARY", LocalDate.now().plusDays(10), "測試生涯規劃", "文件已交接"
        ));
        assertThat(submitted.status()).isEqualTo("PENDING");

        // 切換為直屬主管 mgr01 核准 -> 狀態變 APPROVED，員工仍在職、卡號仍在
        UserDetails mgrPrincipal = userDetailsService.loadUserByUsername("mgr01");
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        mgrPrincipal, null, mgrPrincipal.getAuthorities()));

        ResignationDto approved = resignationService.reviewResignation(
                submitted.requestId(), new ResignationDto.ReviewRequest("APPROVED", "同意離職"));
        assertThat(approved.status()).isEqualTo("APPROVED");
        assertThat(employeeRepository.findById(newEmpId).orElseThrow().getEmploymentStatus())
                .isEqualTo("RESIGNING");
        assertThat(employeeQueryService.findActiveByCardUid("CARD-TEST-9901")).isPresent();

        // 切換為人資 hr01 執行離職原子停權 -> TERMINATED、card_uid 清空、帳號停用且 security_version + 1、COMPLETED
        UserDetails hrPrincipal = userDetailsService.loadUserByUsername("hr01");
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
        UserDetails hr = userDetailsService.loadUserByUsername("hr01");
        Department itDept = departmentRepository.findByDepartmentCodeIgnoreCase("IT").orElseThrow();

        // 1. 驗證「部門代碼 + 毫秒時間戳 (17 碼)」自動員工編號預覽
        String previewBody = mockMvc.perform(get("/api/employee/employees/preview-no")
                        .param("departmentId", String.valueOf(itDept.getDepartmentId()))
                        .with(user(hr)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(previewBody).containsPattern("\"employeeNo\":\"IT\\d{17}\"");

        // 2. 驗證 CSV 範本下載與批次匯入（留空 employeeNo 時自動產生部門代碼＋毫秒時間工號並建立帳號）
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
        assertThat(imported.getEmployeeNo()).matches("^IT\\d{17}$");
        assertThat(userAccountRepository.findByEmployee_EmployeeId(imported.getEmployeeId())).isPresent();

        // 3. 驗證個人自助變更密碼：原密碼錯誤時攔截，原密碼正確時更新密碼並遞增 security_version
        UserDetails emp = userDetailsService.loadUserByUsername("emp01");
        UserAccount empBefore = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();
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

        UserAccount empAfter = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();
        assertThat(empAfter.getSecurityVersion()).isEqualTo(verBefore + 1);
    }

    @Test
    @Transactional
    void sensitivePermissionFourEyesDualApprovalAndDynamicKeyExecutionWork() throws Exception {
        UserDetails admin1 = userDetailsService.loadUserByUsername("admin");
        UserDetails admin2 = userDetailsService.loadUserByUsername("admin2");
        UserAccount admin2Acc = userAccountRepository.findByUsernameWithEmployee("admin2").orElseThrow();
        UserAccount targetAcc = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();
        Permission sensitivePerm = permissionRepository.findByPermissionCodeIgnoreCase("USER_MANAGE").orElseThrow();

        // 1. admin1 提出敏感權限申請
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

        // 2. admin1 嘗試自行覆核自己的申請 -> 違反四眼原則必須拒絕 (403)
        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/review")
                        .with(user(admin1))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED","comment":"嘗試自己核准"}
                                """))
                .andExpect(status().isForbidden());

        // 3. 第二位管理員 admin2 覆核通過 -> APPROVED
        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/review")
                        .with(user(admin2))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"APPROVED","comment":"第二人覆核通過"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"APPROVED\"")));

        // 4. 未附帶一次性動態金鑰執行時必須拒絕 (400)
        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/execute")
                        .with(user(admin2))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        // 5. 核發動態金鑰並執行生效 -> EXECUTED 且受益帳號立即擁有該敏感權限
        String dKey = dynamicKeyService.generateKey(admin2Acc.getUserId(), "執行敏感權限申請 #" + requestId).dynamicKey();
        mockMvc.perform(post("/api/admin/sensitive-requests/" + requestId + "/execute")
                        .with(user(admin2))
                        .with(csrf())
                        .header("X-Dynamic-Auth-Key", dKey))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"status\":\"EXECUTED\"")));

        UserDetails refreshedTarget = userDetailsService.loadUserByUsername("emp01");
        assertThat(refreshedTarget.getAuthorities())
                .extracting("authority")
                .contains("USER_MANAGE");
    }

    @Test
    @Transactional
    void codeReviewGuardsRoleMutexIdorEmergencyContactAndPastResignationDateWork() throws Exception {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        UserAccount adminAcc = userAccountRepository.findByUsernameWithEmployee("admin").orElseThrow();
        UserAccount empAcc = userAccountRepository.findByUsernameWithEmployee("emp01").orElseThrow();

        // 1. [A-08] 禁止同時指派系統管理員 (SYS_ADMIN) 與薪酬 (PAYROLL) 互斥角色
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

        // 2. [A-18] 主管 mgr01 (DIRECT_REPORTS) 猜測非直屬員工 EMP0001 (人資) 的明細 ID 必須回傳 403
        UserDetails mgr = userDetailsService.loadUserByUsername("mgr01");
        Employee hrEmp = employeeRepository.findAllWithDetails().stream()
                .filter(e -> "EMP0001".equals(e.getEmployeeNo())).findFirst().orElseThrow();
        mockMvc.perform(get("/api/employee/employees/" + hrEmp.getEmployeeId()).with(user(mgr)))
                .andExpect(status().isForbidden());

        // 3. [A-19 / A-24] 緊急聯絡人漏填電話時必須攔截 (400)
        UserDetails emp = userDetailsService.loadUserByUsername("emp01");
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/employee/profile")
                        .with(user(emp))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"0912-345-678","emergencyContactName":"王爸爸","emergencyContactRelation":"父子","emergencyContactPhone":""}
                                """))
                .andExpect(status().isBadRequest());

        // 4. [A-25] 提出離職申請時若預計最後在職日早於今日必須攔截
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        emp, null, emp.getAuthorities()));
        assertThatThrownBy(() -> resignationService.submitMyResignation(
                new ResignationDto.SubmitRequest("VOLUNTARY", LocalDate.now().minusDays(1), "測試過去日期", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("今日");
    }
}
