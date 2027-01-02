package com.eeit.hrms.security.config;

import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.EmployeeJobHistory;
import com.eeit.hrms.employee.entity.Position;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeJobHistoryRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.Role;
import com.eeit.hrms.security.entity.RolePermission;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.entity.UserRole;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.RolePermissionRepository;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserRoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class ModuleADataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ModuleADataInitializer.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeJobHistoryRepository jobHistoryRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public ModuleADataInitializer(PermissionRepository permissionRepository,
                                  RoleRepository roleRepository,
                                  RolePermissionRepository rolePermissionRepository,
                                  DepartmentRepository departmentRepository,
                                  PositionRepository positionRepository,
                                  EmployeeRepository employeeRepository,
                                  EmployeeJobHistoryRepository jobHistoryRepository,
                                  UserAccountRepository userAccountRepository,
                                  UserRoleRepository userRoleRepository,
                                  PasswordEncoder passwordEncoder) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.employeeRepository = employeeRepository;
        this.jobHistoryRepository = jobHistoryRepository;
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (roleRepository.count() > 0 || userAccountRepository.count() > 0) {
            ensureSecondAdminAccountExists();
            ensureHrAnalyticsPermissionExists();
            syncOrgGovernancePermissions();
            return;
        }
        log.info("偵測到 HRMSDB 尚無初始權限與帳號，開始建立模組 A 預設種子資料...");

        Map<String, Permission> perms = new LinkedHashMap<>();
        createPerm(perms, "DEPT_READ", "檢視部門主檔", "EMP", false);
        createPerm(perms, "DEPT_MANAGE", "新增修改與停用部門", "EMP", false);
        createPerm(perms, "POSITION_READ", "檢視職位主檔", "EMP", false);
        createPerm(perms, "POSITION_MANAGE", "新增修改與停用職位", "EMP", false);
        createPerm(perms, "EMPLOYEE_READ", "檢視員工名冊與歷程", "EMP", false);
        createPerm(perms, "EMPLOYEE_MANAGE", "員工建檔與職務調動", "EMP", true);
        createPerm(perms, "HR_ANALYTICS_READ", "檢視全公司人力統計圖表", "EMP", false);
        createPerm(perms, "RESIGNATION_REVIEW", "審核離職申請單", "EMP", false);
        createPerm(perms, "RESIGNATION_EXECUTE", "執行離職原子停權", "EMP", true);

        createPerm(perms, "USER_READ", "檢視系統帳號", "SEC", false);
        createPerm(perms, "USER_MANAGE", "管理帳號與安全狀態", "SEC", true);
        createPerm(perms, "ROLE_READ", "檢視角色與權限矩陣", "SEC", false);
        createPerm(perms, "ROLE_MANAGE", "設定角色與權限矩陣", "SEC", true);

        createPerm(perms, "ATTENDANCE_READ", "查詢考勤打卡紀錄", "ATT", false);
        createPerm(perms, "ATTENDANCE_MANAGE", "考勤排班與異常管理", "ATT", false);
        createPerm(perms, "LEAVE_APPLY", "申請請假與加班", "ATT", false);
        createPerm(perms, "LEAVE_APPROVE", "簽核團隊假單", "ATT", false);

        createPerm(perms, "SALARY_READ", "查詢薪資與勞健保資料", "PAY", true);
        createPerm(perms, "SALARY_MANAGE", "執行薪資結算與調薪", "PAY", true);

        createPerm(perms, "RECRUIT_READ", "檢視招募職缺與履歷", "REC", false);
        createPerm(perms, "RECRUIT_MANAGE", "管理職缺、面試與錄取報到", "REC", false);

        Role empRole = createRole("EMPLOYEE", "一般職員", true);
        grant(empRole, perms, "EMPLOYEE_READ", "SELF");
        grant(empRole, perms, "ATTENDANCE_READ", "SELF");
        grant(empRole, perms, "LEAVE_APPLY", "SELF");
        grant(empRole, perms, "SALARY_READ", "SELF");

        Role mgrRole = createRole("DEPT_MANAGER", "直屬主管", true);
        grant(mgrRole, perms, "DEPT_READ", "ALL");
        grant(mgrRole, perms, "POSITION_READ", "ALL");
        grant(mgrRole, perms, "EMPLOYEE_READ", "DIRECT_REPORTS");
        grant(mgrRole, perms, "RESIGNATION_REVIEW", "DIRECT_REPORTS");
        grant(mgrRole, perms, "ATTENDANCE_READ", "DIRECT_REPORTS");
        grant(mgrRole, perms, "LEAVE_APPROVE", "DIRECT_REPORTS");
        grant(mgrRole, perms, "RECRUIT_READ", "ASSIGNED");

        Role dirRole = createRole("SECOND_LEVEL_MGR", "二級主管／部門最高主管", true);
        grant(dirRole, perms, "DEPT_READ", "ALL");
        grant(dirRole, perms, "POSITION_READ", "ALL");
        grant(dirRole, perms, "EMPLOYEE_READ", "ASSIGNED");
        grant(dirRole, perms, "RESIGNATION_REVIEW", "ASSIGNED");
        grant(dirRole, perms, "ATTENDANCE_READ", "ASSIGNED");
        grant(dirRole, perms, "LEAVE_APPROVE", "ASSIGNED");
        grant(dirRole, perms, "RECRUIT_READ", "ASSIGNED");

        Role recruiterRole = createRole("RECRUITER", "招募人員", true);
        grant(recruiterRole, perms, "DEPT_READ", "ALL");
        grant(recruiterRole, perms, "POSITION_READ", "ALL");
        grant(recruiterRole, perms, "RECRUIT_READ", "ALL");
        grant(recruiterRole, perms, "RECRUIT_MANAGE", "ALL");

        Role hrRole = createRole("HR_SPECIALIST", "人事與考勤人員", true);
        grant(hrRole, perms, "DEPT_READ", "ALL");
        grant(hrRole, perms, "POSITION_READ", "ALL");
        grant(hrRole, perms, "EMPLOYEE_READ", "ALL");
        grant(hrRole, perms, "EMPLOYEE_MANAGE", "ALL");
        grant(hrRole, perms, "RESIGNATION_REVIEW", "ALL");
        grant(hrRole, perms, "RESIGNATION_EXECUTE", "ALL");
        grant(hrRole, perms, "ATTENDANCE_READ", "ALL");
        grant(hrRole, perms, "ATTENDANCE_MANAGE", "ALL");
        grant(hrRole, perms, "RECRUIT_READ", "ALL");

        Role payrollRole = createRole("PAYROLL", "薪酬人員", true);
        grant(payrollRole, perms, "DEPT_READ", "ALL");
        grant(payrollRole, perms, "POSITION_READ", "ALL");
        grant(payrollRole, perms, "EMPLOYEE_READ", "ALL");
        grant(payrollRole, perms, "ATTENDANCE_READ", "ALL");
        grant(payrollRole, perms, "SALARY_READ", "ALL");
        grant(payrollRole, perms, "SALARY_MANAGE", "ALL");

        Role hrMgrRole = createRole("HR_MANAGER", "人事主管", true);
        grant(hrMgrRole, perms, "DEPT_READ", "ALL");
        grant(hrMgrRole, perms, "DEPT_MANAGE", "ALL");
        grant(hrMgrRole, perms, "POSITION_READ", "ALL");
        grant(hrMgrRole, perms, "POSITION_MANAGE", "ALL");
        grant(hrMgrRole, perms, "EMPLOYEE_READ", "ALL");
        grant(hrMgrRole, perms, "HR_ANALYTICS_READ", "ALL");
        grant(hrMgrRole, perms, "RESIGNATION_REVIEW", "ALL");
        grant(hrMgrRole, perms, "RECRUIT_READ", "ALL");
        grant(hrMgrRole, perms, "ATTENDANCE_READ", "ALL");
        grant(hrMgrRole, perms, "LEAVE_APPROVE", "ASSIGNED");
        grant(hrMgrRole, perms, "SALARY_READ", "ALL");

        Role sysAdmin = createRole("SYS_ADMIN", "資訊／MIS（系統管理員）", true);
        grant(sysAdmin, perms, "USER_READ", "ALL");
        grant(sysAdmin, perms, "USER_MANAGE", "ALL");
        grant(sysAdmin, perms, "ROLE_READ", "ALL");
        grant(sysAdmin, perms, "ROLE_MANAGE", "ALL");
        grant(sysAdmin, perms, "DEPT_READ", "ALL");
        grant(sysAdmin, perms, "POSITION_READ", "ALL");

        Role gaRole = createRole("GENERAL_AFFAIRS", "總務／行政", true);
        grant(gaRole, perms, "DEPT_READ", "ALL");
        grant(gaRole, perms, "POSITION_READ", "ALL");
        grant(gaRole, perms, "EMPLOYEE_READ", "ALL");

        Role financeRole = createRole("FINANCE", "財務／會計出納", true);
        grant(financeRole, perms, "DEPT_READ", "ALL");
        grant(financeRole, perms, "POSITION_READ", "ALL");
        grant(financeRole, perms, "EMPLOYEE_READ", "ALL");
        grant(financeRole, perms, "SALARY_READ", "ALL");

        Role gmRole = createRole("GENERAL_MANAGER", "總經理", true);
        grant(gmRole, perms, "DEPT_READ", "ALL");
        grant(gmRole, perms, "DEPT_MANAGE", "ALL");
        grant(gmRole, perms, "POSITION_READ", "ALL");
        grant(gmRole, perms, "POSITION_MANAGE", "ALL");
        grant(gmRole, perms, "EMPLOYEE_READ", "ALL");
        grant(gmRole, perms, "HR_ANALYTICS_READ", "ALL");
        grant(gmRole, perms, "RESIGNATION_REVIEW", "ALL");
        grant(gmRole, perms, "RECRUIT_READ", "ALL");
        grant(gmRole, perms, "LEAVE_APPROVE", "ALL");
        grant(gmRole, perms, "SALARY_READ", "ALL");

        Department deptExec = createDept("EXEC", "總經理室", "台北總部 12F");
        Department deptHr = createDept("HR", "人力資源部", "台北總部 8F");
        Department deptIt = createDept("IT", "資訊研發部", "台北總部 10F");
        Department deptFin = createDept("FIN", "財務會計部", "台北總部 9F");
        Department deptGa = createDept("GA", "總務行政部", "台北總部 8F");

        Position posGm = createPos("GM", "總經理", "企業營運決策與跨部門最高核決");
        Position posDir = createPos("DIRECTOR", "研發處長", "跨組編制預算與部門最高管理");
        Position posHrMgr = createPos("HR_MGR", "人資主管", "人資政策治理與薪酬招募覆核");
        Position posMgr = createPos("MGR", "部門經理", "負責部門營運與第一線團隊人員管理");
        Position posHr = createPos("HR_SPEC", "人事與考勤專員", "負責人事組織、員工生命週期與考勤月結作業");
        Position posRec = createPos("REC_SPEC", "招募專員", "負責職缺曝光、履歷篩選與面試報到推進");
        Position posPay = createPos("PAY_SPEC", "薪酬專員", "負責核薪勞健保、月度薪資結算與薪資條發布");
        Position posSrEng = createPos("SR_ENG", "資深軟體工程師", "負責核心系統架構設計與應用開發");
        Position posFin = createPos("FIN_SPEC", "財務會計專員", "負責人事費用入帳核對與出納薪轉作業");
        Position posStaff = createPos("STAFF", "總務行政專員", "負責實體門禁卡配發、辦公資產管理與行政支援");

        Employee empGm = createEmp("20210104090000010", "周志遠", "MALE", "chihyuan.chou@eeit-hrms.local", "0910-100-010",
                deptExec, posGm, null, LocalDate.of(2021, 1, 4), "CARD-EX-0010");

        Employee empHrMgr = createEmp("20220502090000005", "許雅筑", "FEMALE", "yachu.hsu@eeit-hrms.local", "0918-600-005",
                deptHr, posHrMgr, empGm, LocalDate.of(2022, 5, 2), "CARD-HR-0005");
        Employee empDir = createEmp("20220315090000004", "張哲維", "MALE", "chewei.chang@eeit-hrms.local", "0916-500-004",
                deptIt, posDir, empGm, LocalDate.of(2022, 3, 15), "CARD-IT-0004");

        Employee empHr = createEmp("20240301090000001", "林雅婷", "FEMALE", "yating.lin@eeit-hrms.local", "0912-345-678",
                deptHr, posHr, empHrMgr, LocalDate.of(2024, 3, 1), "CARD-HR-0001");
        Employee empRec = createEmp("20240603090000006", "吳佳穎", "FEMALE", "chiaying.wu@eeit-hrms.local", "0920-700-006",
                deptHr, posRec, empHrMgr, LocalDate.of(2024, 6, 3), "CARD-HR-0006");
        Employee empPay = createEmp("20240415090000007", "鄭宇軒", "MALE", "yuhsuan.cheng@eeit-hrms.local", "0921-800-007",
                deptHr, posPay, empHrMgr, LocalDate.of(2024, 4, 15), "CARD-HR-0007");

        Employee empMgr = createEmp("20230715090000002", "陳建宏", "MALE", "chienhung.chen@eeit-hrms.local", "0922-888-168",
                deptIt, posMgr, empDir, LocalDate.of(2023, 7, 15), "CARD-IT-0002");
        Employee empDev = createEmp("20250210090000003", "王小明", "MALE", "hsiaoming.wang@eeit-hrms.local", "0933-555-999",
                deptIt, posSrEng, empMgr, LocalDate.of(2025, 2, 10), "CARD-IT-0003");

        Employee empFin = createEmp("20240812090000009", "黃詩涵", "FEMALE", "shihhan.huang@eeit-hrms.local", "0926-900-009",
                deptFin, posFin, empGm, LocalDate.of(2024, 8, 12), "CARD-FN-0009");
        Employee empGa = createEmp("20240902090000008", "蔡宗翰", "MALE", "tsunghan.tsai@eeit-hrms.local", "0928-010-008",
                deptGa, posStaff, empGm, LocalDate.of(2024, 9, 2), "CARD-GA-0008");

        String encodedPwd = passwordEncoder.encode("Password@123");

        createAccount("admin", encodedPwd, null, sysAdmin);
        createAccount("admin2", encodedPwd, null, sysAdmin);

        createAccount(empDev.getEmployeeNo(), encodedPwd, empDev, empRole);

        createAccount(empMgr.getEmployeeNo(), encodedPwd, empMgr, mgrRole, empRole);

        createAccount(empDir.getEmployeeNo(), encodedPwd, empDir, dirRole, empRole);

        createAccount(empRec.getEmployeeNo(), encodedPwd, empRec, recruiterRole, empRole);

        createAccount(empHr.getEmployeeNo(), encodedPwd, empHr, hrRole, empRole);

        createAccount(empPay.getEmployeeNo(), encodedPwd, empPay, payrollRole, empRole);

        createAccount(empHrMgr.getEmployeeNo(), encodedPwd, empHrMgr, hrMgrRole, empRole);

        createAccount(empGa.getEmployeeNo(), encodedPwd, empGa, gaRole, empRole);

        createAccount(empFin.getEmployeeNo(), encodedPwd, empFin, financeRole, empRole);

        createAccount(empGm.getEmployeeNo(), encodedPwd, empGm, gmRole, empRole);

        log.info("模組 A 預設 11 組常態角色與對應示範帳號建立完成（密碼統一為 Password@123）。");
    }

    private void createPerm(Map<String, Permission> map, String code, String name, String module, boolean sensitive) {
        Permission p = new Permission();
        p.setPermissionCode(code);
        p.setPermissionName(name);
        p.setModuleCode(module);
        p.setIsSensitive(sensitive);
        p.setIsActive(true);
        map.put(code, permissionRepository.save(p));
    }

    private Role createRole(String code, String name, boolean isProtected) {
        Role r = new Role();
        r.setRoleCode(code);
        r.setRoleName(name);
        r.setIsProtected(isProtected);
        r.setIsActive(true);
        return roleRepository.save(r);
    }

    private void grant(Role role, Map<String, Permission> perms, String permCode, String scope) {
        Permission p = perms.get(permCode);
        if (p != null) {
            rolePermissionRepository.save(new RolePermission(role, p, scope, null));
        }
    }

    private Department createDept(String code, String name, String location) {
        Department d = new Department();
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setLocation(location);
        d.setIsActive(true);
        return departmentRepository.save(d);
    }

    private Position createPos(String code, String name, String desc) {
        Position p = new Position();
        p.setPositionCode(code);
        p.setPositionName(name);
        p.setDescription(desc);
        p.setIsActive(true);
        return positionRepository.save(p);
    }

    private Employee createEmp(String no, String name, String gender, String email, String phone,
                               Department dept, Position pos, Employee mgr,
                               LocalDate hireDate, String cardUid) {
        Employee e = new Employee();
        e.setEmployeeNo(no);
        e.setFullName(name);
        e.setGender(gender);
        e.setEmail(email);
        e.setPhone(phone);
        e.setDepartment(dept);
        e.setPosition(pos);
        e.setManager(mgr);
        e.setHireDate(hireDate);
        e.setCardUid(cardUid);
        e.setEmploymentStatus("ACTIVE");
        e.setEmergencyContactName("家屬聯絡人");
        e.setEmergencyContactRelation("配偶");
        e.setEmergencyContactPhone("0900-111-222");
        Employee saved = employeeRepository.save(e);

        EmployeeJobHistory h = new EmployeeJobHistory();
        h.setEmployee(saved);
        h.setChangeType("HIRE");
        h.setEffectiveDate(hireDate);
        h.setNewDepartment(dept);
        h.setNewPosition(pos);
        h.setNewManager(mgr);
        h.setReason("系統初始化建檔");
        jobHistoryRepository.save(h);
        return saved;
    }

    private void ensureSecondAdminAccountExists() {
        if (!userAccountRepository.existsByUsernameIgnoreCase("admin2")) {
            roleRepository.findByRoleCodeIgnoreCase("SYS_ADMIN").ifPresent(sysAdmin -> {
                createAccount("admin2", passwordEncoder.encode("Password@123"), null, sysAdmin);
                log.info("已自動補齊第二組系統管理員測試帳號 admin2（供雙人覆核四眼原則展示使用）。");
            });
        }
    }

    private void ensureHrAnalyticsPermissionExists() {
        if (permissionRepository.findByPermissionCodeIgnoreCase("HR_ANALYTICS_READ").isEmpty()) {
            Permission p = new Permission();
            p.setPermissionCode("HR_ANALYTICS_READ");
            p.setPermissionName("檢視全公司人力統計圖表");
            p.setModuleCode("EMP");
            p.setIsSensitive(false);
            p.setIsActive(true);
            Permission savedPerm = permissionRepository.save(p);

            for (String roleCode : java.util.List.of("HR_MANAGER", "GENERAL_MANAGER")) {
                roleRepository.findByRoleCodeIgnoreCase(roleCode).ifPresent(role ->
                        rolePermissionRepository.save(new RolePermission(role, savedPerm, "ALL", null))
                );
            }
            log.info("已自動補齊 HR_ANALYTICS_READ 權限並授權予管理層角色（HR_MANAGER、GENERAL_MANAGER）。");
        }
    }

    private void syncOrgGovernancePermissions() {
        java.util.Set<String> orgManageCodes = java.util.Set.of("DEPT_MANAGE", "POSITION_MANAGE");

        roleRepository.findByRoleCodeIgnoreCase("HR_SPECIALIST").ifPresent(hrRole -> {
            java.util.List<RolePermission> toRemove = rolePermissionRepository
                    .findByRoleIdWithPermission(hrRole.getRoleId())
                    .stream()
                    .filter(rp -> rp.getPermission() != null
                            && orgManageCodes.contains(rp.getPermission().getPermissionCode().toUpperCase()))
                    .toList();
            if (!toRemove.isEmpty()) {
                rolePermissionRepository.deleteAll(toRemove);
                rolePermissionRepository.flush();
                log.info("已從 HR_SPECIALIST 收回組織架構治理權限（DEPT_MANAGE、POSITION_MANAGE）。");
            }
        });

        for (String permCode : java.util.List.of("DEPT_MANAGE", "POSITION_MANAGE")) {
            permissionRepository.findByPermissionCodeIgnoreCase(permCode).ifPresent(perm -> {
                for (String roleCode : java.util.List.of("HR_MANAGER", "GENERAL_MANAGER")) {
                    roleRepository.findByRoleCodeIgnoreCase(roleCode).ifPresent(role -> {
                        boolean alreadyGranted = rolePermissionRepository
                                .findByRoleIdWithPermission(role.getRoleId())
                                .stream()
                                .anyMatch(rp -> rp.getPermission() != null
                                        && perm.getPermissionId().equals(rp.getPermission().getPermissionId()));
                        if (!alreadyGranted) {
                            rolePermissionRepository.save(new RolePermission(role, perm, "ALL", null));
                            log.info("已補授 {} 權限予管理層角色 {}。", permCode, roleCode);
                        }
                    });
                }
            });
        }
    }

    private void createAccount(String username, String passwordHash, Employee emp, Role... roles) {
        UserAccount u = new UserAccount();
        u.setUsername(username);
        u.setPasswordHash(passwordHash);
        u.setEmployee(emp);
        u.setIsActive(true);
        u.setAccountLocked(false);
        u.setSecurityVersion(1);
        UserAccount saved = userAccountRepository.save(u);
        for (Role r : roles) {
            userRoleRepository.save(new UserRole(saved, r, null));
        }
    }
}
