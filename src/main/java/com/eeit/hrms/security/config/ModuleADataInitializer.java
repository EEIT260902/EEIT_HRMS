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

/**
 * 模組 A 冪等種子資料初始化器：僅在資料庫尚無角色與帳號時自動寫入預設權限、角色、組織與測試帳號。
 */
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
            return;
        }
        log.info("偵測到 HRMSDB 尚無初始權限與帳號，開始建立模組 A 預設種子資料...");

        // 1. 建立功能權限目錄 (涵蓋 A / B / C / D 模組權限代碼)
        Map<String, Permission> perms = new LinkedHashMap<>();
        createPerm(perms, "DEPT_READ", "檢視部門主檔", "EMP", false);
        createPerm(perms, "DEPT_MANAGE", "新增修改與停用部門", "EMP", false);
        createPerm(perms, "POSITION_READ", "檢視職位主檔", "EMP", false);
        createPerm(perms, "POSITION_MANAGE", "新增修改與停用職位", "EMP", false);
        createPerm(perms, "EMPLOYEE_READ", "檢視員工名冊與歷程", "EMP", false);
        createPerm(perms, "EMPLOYEE_MANAGE", "員工建檔與職務調動", "EMP", true);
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

        // 2. 建立 4 組核心保護角色
        // ⚠️ 職責分離：SYS_ADMIN (admin) 預設絕不授予 SALARY_READ / SALARY_MANAGE！
        Role sysAdmin = createRole("SYS_ADMIN", "系統管理員", true);
        grant(sysAdmin, perms, "USER_READ", "ALL");
        grant(sysAdmin, perms, "USER_MANAGE", "ALL");
        grant(sysAdmin, perms, "ROLE_READ", "ALL");
        grant(sysAdmin, perms, "ROLE_MANAGE", "ALL");
        grant(sysAdmin, perms, "DEPT_READ", "ALL");
        grant(sysAdmin, perms, "POSITION_READ", "ALL");

        Role hrRole = createRole("HR_SPECIALIST", "人資專員", true);
        grant(hrRole, perms, "DEPT_READ", "ALL");
        grant(hrRole, perms, "DEPT_MANAGE", "ALL");
        grant(hrRole, perms, "POSITION_READ", "ALL");
        grant(hrRole, perms, "POSITION_MANAGE", "ALL");
        grant(hrRole, perms, "EMPLOYEE_READ", "ALL");
        grant(hrRole, perms, "EMPLOYEE_MANAGE", "ALL");
        grant(hrRole, perms, "RESIGNATION_REVIEW", "ALL");
        grant(hrRole, perms, "RESIGNATION_EXECUTE", "ALL");
        grant(hrRole, perms, "RECRUIT_READ", "ALL");
        grant(hrRole, perms, "RECRUIT_MANAGE", "ALL");
        grant(hrRole, perms, "ATTENDANCE_READ", "ALL");
        grant(hrRole, perms, "ATTENDANCE_MANAGE", "ALL");
        grant(hrRole, perms, "SALARY_READ", "ALL");
        grant(hrRole, perms, "SALARY_MANAGE", "ALL");

        Role mgrRole = createRole("DEPT_MANAGER", "部門主管", true);
        grant(mgrRole, perms, "DEPT_READ", "ALL");
        grant(mgrRole, perms, "POSITION_READ", "ALL");
        grant(mgrRole, perms, "EMPLOYEE_READ", "DIRECT_REPORTS");
        grant(mgrRole, perms, "RESIGNATION_REVIEW", "DIRECT_REPORTS");
        grant(mgrRole, perms, "ATTENDANCE_READ", "DIRECT_REPORTS");
        grant(mgrRole, perms, "LEAVE_APPROVE", "DIRECT_REPORTS");
        grant(mgrRole, perms, "RECRUIT_READ", "ASSIGNED");

        Role empRole = createRole("EMPLOYEE", "一般員工", true);
        grant(empRole, perms, "EMPLOYEE_READ", "SELF");
        grant(empRole, perms, "ATTENDANCE_READ", "SELF");
        grant(empRole, perms, "LEAVE_APPLY", "SELF");
        grant(empRole, perms, "SALARY_READ", "SELF");

        // 3. 建立預設部門與職位
        Department deptHr = createDept("HR", "人力資源部", "台北總部 8F");
        Department deptIt = createDept("IT", "資訊研發部", "台北總部 10F");
        createDept("FIN", "財務會計部", "台北總部 9F");

        Position posMgr = createPos("MGR", "部門經理", "負責部門營運與團隊人員管理");
        Position posHr = createPos("HR_SPEC", "人資專員", "負責人事組織、招募與薪酬作業");
        Position posSrEng = createPos("SR_ENG", "資深軟體工程師", "負責核心系統架構設計與開發");
        createPos("STAFF", "行政專員", "一般行政與專案支援");

        // 4. 建立示範員工與異動歷程
        Employee empHr = createEmp("EMP0001", "林雅婷", "yating.lin@eeit-hrms.local", "0912-345-678",
                deptHr, posHr, null, LocalDate.of(2024, 3, 1), "CARD-HR-0001");
        Employee empMgr = createEmp("EMP0002", "陳建宏", "chienhung.chen@eeit-hrms.local", "0922-888-168",
                deptIt, posMgr, null, LocalDate.of(2023, 7, 15), "CARD-IT-0002");
        Employee empDev = createEmp("EMP0003", "王小明", "hsiaoming.wang@eeit-hrms.local", "0933-555-999",
                deptIt, posSrEng, empMgr, LocalDate.of(2025, 2, 10), "CARD-IT-0003");

        // 5. 建立 4 組測試帳號 (密碼統一為 Password@123)
        String encodedPwd = passwordEncoder.encode("Password@123");

        createAccount("admin", encodedPwd, null, sysAdmin);
        createAccount("admin2", encodedPwd, null, sysAdmin);
        createAccount("hr01", encodedPwd, empHr, hrRole, empRole);
        // 部門主管 (一人多角: DEPT_MANAGER + EMPLOYEE)
        createAccount("mgr01", encodedPwd, empMgr, mgrRole, empRole);
        // 一般員工 (直屬主管為 mgr01 陳建宏)
        createAccount("emp01", encodedPwd, empDev, empRole);

        log.info("模組 A 預設種子資料建立完成（測試帳號: admin / hr01 / mgr01 / emp01，密碼皆為 Password@123）。");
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

    private Employee createEmp(String no, String name, String email, String phone,
                               Department dept, Position pos, Employee mgr,
                               LocalDate hireDate, String cardUid) {
        Employee e = new Employee();
        e.setEmployeeNo(no);
        e.setFullName(name);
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
