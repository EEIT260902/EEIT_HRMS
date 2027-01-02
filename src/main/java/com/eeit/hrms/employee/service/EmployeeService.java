package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ForbiddenOperationException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.service.AccountCredentialMailService;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeAnalyticsDto;
import com.eeit.hrms.employee.dto.EmployeeSaveRequest;
import com.eeit.hrms.employee.dto.EmployeeSelfProfileUpdateRequest;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.JobHistoryDto;
import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.EmployeeJobHistory;
import com.eeit.hrms.employee.entity.Position;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeJobHistoryRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.entity.UserRole;
import com.eeit.hrms.security.repository.RoleRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserRoleRepository;
import com.eeit.hrms.security.service.AuditLogService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class EmployeeService {

    private static final Set<String> VALID_CHANGE_TYPES = Set.of("TRANSFER", "PROMOTION", "MANAGER_CHANGE");
    private static final DateTimeFormatter MILLIS_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final ZoneId TAIPEI_ZONE = ZoneId.of("Asia/Taipei");

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final EmployeeJobHistoryRepository jobHistoryRepository;
    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AvatarStorageService avatarStorageService;
    private final AuditLogService auditLogService;
    private final AccountCredentialMailService credentialMailService;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           PositionRepository positionRepository,
                           EmployeeJobHistoryRepository jobHistoryRepository,
                           UserAccountRepository userAccountRepository,
                           RoleRepository roleRepository,
                           UserRoleRepository userRoleRepository,
                           PasswordEncoder passwordEncoder,
                           CurrentUserProvider currentUserProvider,
                           AvatarStorageService avatarStorageService,
                           AuditLogService auditLogService,
                           AccountCredentialMailService credentialMailService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.jobHistoryRepository = jobHistoryRepository;
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.avatarStorageService = avatarStorageService;
        this.auditLogService = auditLogService;
        this.credentialMailService = credentialMailService;
    }

    @Transactional(readOnly = true)
    public String generateTimestampEmployeeNo() {
        return generateTimestampEmployeeNo(Set.of());
    }

    @Transactional(readOnly = true)
    public String generateTimestampEmployeeNo(Long departmentId) {
        return generateTimestampEmployeeNo(Set.of());
    }

    public String generateTimestampEmployeeNo(Set<String> reservedInBatch) {
        LocalDateTime cursor = LocalDateTime.now(TAIPEI_ZONE);
        String candidate;
        do {
            candidate = cursor.format(MILLIS_NO_FMT);
            cursor = cursor.plusNanos(1_000_000L);
        } while ((reservedInBatch != null && reservedInBatch.contains(candidate))
                || employeeRepository.existsByEmployeeNoIgnoreCase(candidate));
        return candidate;
    }

    public String generateTimestampEmployeeNoByCode(String rawDeptCode, Set<String> reservedInBatch) {
        return generateTimestampEmployeeNo(reservedInBatch);
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummaryDto> findVisibleEmployees() {
        DataScope scope = currentUserProvider.getDataScope("EMPLOYEE_READ");
        if (currentUserProvider.hasAuthority("EMPLOYEE_MANAGE") || scope == DataScope.ALL) {
            return employeeRepository.findAllWithDetails()
                    .stream()
                    .map(this::toSummary)
                    .toList();
        }
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId == null) {
            return List.of();
        }
        if (scope == DataScope.ASSIGNED) {
            Long selfDeptId = employeeRepository.findByIdWithDetails(currentEmpId)
                    .map(self -> self.getDepartment() != null ? self.getDepartment().getDepartmentId() : null)
                    .orElse(null);
            return employeeRepository.findAllWithDetails()
                    .stream()
                    .filter(e -> e.getEmployeeId().equals(currentEmpId)
                            || (selfDeptId != null && e.getDepartment() != null && selfDeptId.equals(e.getDepartment().getDepartmentId()))
                            || (e.getManager() != null && currentEmpId.equals(e.getManager().getEmployeeId())))
                    .map(this::toSummary)
                    .toList();
        }
        if (scope == DataScope.DIRECT_REPORTS) {
            return employeeRepository.findAllWithDetails()
                    .stream()
                    .filter(e -> e.getEmployeeId().equals(currentEmpId)
                            || (e.getManager() != null && currentEmpId.equals(e.getManager().getEmployeeId())))
                    .map(this::toSummary)
                    .toList();
        }
        return employeeRepository.findByIdWithDetails(currentEmpId)
                .map(this::toSummary)
                .stream()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<JobHistoryDto> findVisibleCompanyHistories(List<EmployeeSummaryDto> visibleEmployees) {
        if (visibleEmployees == null || visibleEmployees.isEmpty()) {
            return List.of();
        }
        List<Long> ids = visibleEmployees.stream().map(EmployeeSummaryDto::employeeId).toList();
        return jobHistoryRepository.findByEmployeeIdsWithDetails(ids)
                .stream()
                .map(EmployeeMapper::toJobHistoryDto)
                .toList();
    }

    public EmployeeAnalyticsDto buildAnalytics(List<EmployeeSummaryDto> employees,
                                               List<DepartmentDto> activeDepartments) {
        return buildAnalytics(employees, activeDepartments, List.of());
    }

    public EmployeeAnalyticsDto buildAnalytics(List<EmployeeSummaryDto> employees,
                                               List<DepartmentDto> activeDepartments,
                                               List<JobHistoryDto> companyHistories) {
        long total = employees.size();
        long working = 0;
        long regular = 0;
        long probation = 0;
        long flexible = 0;
        long otherRoster = 0;
        long separated = 0;
        long cardBound = 0;

        Map<Long, Long> deptCounts = new LinkedHashMap<>();
        Map<Long, Long> directReports = new LinkedHashMap<>();

        for (EmployeeSummaryDto e : employees) {
            String st = e.employmentStatus();
            if (EmploymentStatus.isSeparatedCode(st)) {
                separated++;
                continue;
            }
            working++;
            if (e.cardUid() != null && !e.cardUid().isBlank()) {
                cardBound++;
            }
            if (e.departmentId() != null) {
                deptCounts.merge(e.departmentId(), 1L, Long::sum);
            }
            if (e.managerId() != null) {
                directReports.merge(e.managerId(), 1L, Long::sum);
            }

            if ("ACTIVE".equals(st)) {
                regular++;
            } else if ("PROBATION".equals(st)) {
                probation++;
            } else if ("CONTRACT".equals(st) || "PART_TIME".equals(st) || "INTERN".equals(st)) {
                flexible++;
            } else {
                otherRoster++;
            }
        }

        int regularPct = 0;
        int probationPct = 0;
        int flexiblePct = 0;
        int otherPct = 0;
        if (working > 0) {
            regularPct = (int) Math.round(regular * 100.0 / working);
            probationPct = (int) Math.round(probation * 100.0 / working);
            flexiblePct = (int) Math.round(flexible * 100.0 / working);
            otherPct = otherRoster > 0
                    ? Math.max(0, 100 - regularPct - probationPct - flexiblePct)
                    : 0;
        }

        int cardPct = working > 0 ? (int) Math.round(cardBound * 100.0 / working) : 0;

        YearMonth currentMonth = YearMonth.now(TAIPEI_ZONE);
        List<JobHistoryDto> histories = companyHistories != null ? companyHistories : List.of();
        long totalHistories = histories.size();
        long monthlyChanges = 0;
        long monthlyHires = 0;
        long monthlyTransfers = 0;
        long monthlySeparations = 0;
        for (JobHistoryDto h : histories) {
            if (h.effectiveDate() != null && YearMonth.from(h.effectiveDate()).equals(currentMonth)) {
                monthlyChanges++;
                if ("HIRE".equals(h.changeType())) {
                    monthlyHires++;
                } else if ("TERMINATION".equals(h.changeType())) {
                    monthlySeparations++;
                } else {
                    monthlyTransfers++;
                }
            }
        }

        List<EmployeeAnalyticsDto.DeptBarItem> bars = new ArrayList<>();
        for (DepartmentDto d : activeDepartments) {
            long cnt = deptCounts.getOrDefault(d.departmentId(), 0L);
            int pct = working > 0 ? (int) Math.round(cnt * 100.0 / working) : 0;
            bars.add(new EmployeeAnalyticsDto.DeptBarItem(d.departmentCode(), d.departmentName(), cnt, pct));
        }

        return new EmployeeAnalyticsDto(
                total, working, regular, probation, flexible, otherRoster, separated,
                regularPct, probationPct, flexiblePct, otherPct,
                cardBound, cardPct,
                monthlyChanges, monthlyHires, monthlyTransfers, monthlySeparations, totalHistories,
                bars, directReports
        );
    }

    @Transactional(readOnly = true)
    public EmployeeSummaryDto getById(Long employeeId) {
        Employee emp = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));
        assertCanReadEmployee(emp);
        return toSummary(emp);
    }

    @Transactional(readOnly = true)
    public EmployeeSummaryDto getCurrentEmployeeProfile() {
        Long empId = currentUserProvider.getCurrentEmployeeId();
        if (empId == null) {
            throw new BusinessException("目前登入帳號未關聯員工資料");
        }
        return employeeRepository.findByIdWithDetails(empId)
                .map(this::toSummary)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));
    }

    @Transactional(readOnly = true)
    public List<JobHistoryDto> getJobHistories(Long employeeId) {
        Employee emp = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));
        assertCanReadEmployee(emp);
        return jobHistoryRepository.findByEmployeeIdWithDetails(employeeId)
                .stream()
                .map(EmployeeMapper::toJobHistoryDto)
                .toList();
    }

    @Transactional
    public EmployeeSummaryDto createEmployee(EmployeeSaveRequest req) {
        Department dept = getActiveDepartment(req.departmentId());
        Position pos = getActivePosition(req.positionId());
        Employee manager = resolveAndValidateManager(null, req.managerId());

        String empNo = (req.employeeNo() != null && !req.employeeNo().isBlank())
                ? req.employeeNo().trim()
                : generateTimestampEmployeeNo(Set.of());
        validateNumericEmployeeNo(empNo);

        String email = req.email().trim().toLowerCase();
        String cardUid = trimToNull(req.cardUid());
        String status = req.employmentStatus().trim().toUpperCase();

        if (!EmploymentStatus.HR_EDITABLE_CODES.contains(status)) {
            throw new BusinessException("請選擇有效的在職或聘僱狀態");
        }
        if (employeeRepository.existsByEmployeeNoIgnoreCase(empNo)) {
            throw new BusinessException("員工編號「" + empNo + "」已存在");
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("電子郵件「" + email + "」已被其他員工使用");
        }
        if (cardUid != null && employeeRepository.existsByCardUidIgnoreCase(cardUid)) {
            throw new BusinessException("門禁卡號「" + cardUid + "」已被其他員工綁定");
        }

        String phone = trimToNull(req.phone());
        String gender = normalizeGender(req.gender());
        String emgName = trimToNull(req.emergencyContactName());
        String emgRel = trimToNull(req.emergencyContactRelation());
        String emgPhone = trimToNull(req.emergencyContactPhone());
        validatePhoneAndEmergencyContact(phone, emgName, emgRel, emgPhone);

        Employee emp = new Employee();
        emp.setEmployeeNo(empNo);
        emp.setFullName(req.fullName().trim());
        emp.setGender(gender);
        emp.setEmail(email);
        emp.setPhone(phone);
        emp.setDepartment(dept);
        emp.setPosition(pos);
        emp.setManager(manager);
        emp.setHireDate(req.hireDate());
        emp.setCardUid(cardUid);
        emp.setEmploymentStatus(status);
        emp.setEmergencyContactName(emgName);
        emp.setEmergencyContactRelation(emgRel);
        emp.setEmergencyContactPhone(emgPhone);

        Employee saved = employeeRepository.save(emp);

        EmployeeJobHistory hireHistory = new EmployeeJobHistory();
        hireHistory.setEmployee(saved);
        hireHistory.setChangeType("HIRE");
        hireHistory.setEffectiveDate(saved.getHireDate());
        hireHistory.setNewDepartment(dept);
        hireHistory.setNewPosition(pos);
        hireHistory.setNewManager(manager);
        hireHistory.setReason(trimToNull(req.changeReason()) != null ? req.changeReason().trim() : "新進人員建檔");
        hireHistory.setChangedBy(currentUserProvider.getCurrentUserId());
        jobHistoryRepository.save(hireHistory);

        if (Boolean.TRUE.equals(req.createAccount())) {
            String username = empNo;
            if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
                throw new BusinessException("登入帳號「" + username + "」已存在");
            }
            String customPwd = trimToNull(req.initialPassword());
            boolean generatedRandomPwd = (customPwd == null);
            String rawPwd = generatedRandomPwd
                    ? credentialMailService.generateRandomPassword()
                    : customPwd;

            UserAccount account = new UserAccount();
            account.setEmployee(saved);
            account.setUsername(username);
            account.setPasswordHash(passwordEncoder.encode(rawPwd));
            account.setIsActive(true);
            account.setSecurityVersion(1);
            account.setMustChangePassword(generatedRandomPwd);
            UserAccount savedAccount = userAccountRepository.save(account);

            roleRepository.findByRoleCodeIgnoreCase("EMPLOYEE").ifPresent(empRole ->
                    userRoleRepository.save(new UserRole(savedAccount, empRole, currentUserProvider.getCurrentUserId()))
            );

            credentialMailService.sendWelcomeCredentialsAfterCommit(
                    email, saved.getFullName(), empNo, username, rawPwd
            );
        }

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "EMPLOYEE_CREATE", "EMP", "employees", String.valueOf(saved.getEmployeeId()),
                "SUCCESS", null, "新增員工：" + saved.getEmployeeNo() + " " + saved.getFullName());

        return toSummary(saved);
    }

    @Transactional
    public int importEmployeesFromCsv(MultipartFile file, boolean createAccounts) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("請選擇要匯入的 CSV 檔案");
        }

        Set<String> batchNos = new HashSet<>();
        int imported = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNum = 0;
            boolean hasGenderColumn = false;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (lineNum == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (line.isBlank()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                if (lineNum == 1 && !cols.isEmpty() && (cols.get(0).equalsIgnoreCase("fullName")
                        || cols.get(0).contains("姓名"))) {
                    hasGenderColumn = cols.size() > 1 && (cols.get(1).equalsIgnoreCase("gender") || cols.get(1).contains("性別"));
                    continue;
                }
                int minCols = hasGenderColumn ? 6 : 5;
                if (cols.size() < minCols) {
                    throw new BusinessException("第 " + lineNum + " 列欄位不足（至少需包含：姓名、信箱、電話、部門代碼、職位代碼）");
                }

                int idx = 0;
                String fullName = cols.get(idx++).trim();
                String genderStr = hasGenderColumn ? cols.get(idx++).trim() : null;
                String email = cols.get(idx++).trim();
                String phone = cols.get(idx++).trim();
                String deptCode = cols.get(idx++).trim();
                String posCode = cols.get(idx++).trim();
                String hireDateStr = cols.size() > idx ? cols.get(idx++).trim() : "";
                String statusRaw = cols.size() > idx ? cols.get(idx++).trim() : "";
                String statusStr = statusRaw.isBlank() ? "PROBATION" : statusRaw.toUpperCase();
                String cardUid = cols.size() > idx ? cols.get(idx++).trim() : "";
                String customEmpNo = cols.size() > idx ? cols.get(idx).trim() : "";

                final int rowNo = lineNum;
                Department dept = departmentRepository.findByDepartmentCodeIgnoreCase(deptCode)
                        .orElseThrow(() -> new BusinessException("第 " + rowNo + " 列：查無部門代碼「" + deptCode + "」"));
                Position pos = positionRepository.findByPositionCodeIgnoreCase(posCode)
                        .orElseThrow(() -> new BusinessException("第 " + rowNo + " 列：查無職位代碼「" + posCode + "」"));

                LocalDate hireDate;
                try {
                    hireDate = hireDateStr.isBlank() ? LocalDate.now() : LocalDate.parse(hireDateStr);
                } catch (Exception ex) {
                    throw new BusinessException("第 " + lineNum + " 列：到職日期格式應為 YYYY-MM-DD");
                }

                String empNo = !customEmpNo.isBlank()
                        ? customEmpNo.trim()
                        : generateTimestampEmployeeNo(batchNos);
                validateNumericEmployeeNo(empNo);
                batchNos.add(empNo);

                createEmployee(new EmployeeSaveRequest(
                        empNo, fullName, genderStr, email, phone,
                        dept.getDepartmentId(), pos.getPositionId(), null,
                        hireDate, cardUid, statusStr,
                        null, null, null,
                        "HIRE", hireDate, "CSV 批次匯入建檔",
                        createAccounts, null, null
                ));
                imported++;
            }
        } catch (IOException ex) {
            throw new BusinessException("讀取 CSV 檔案失敗，請確認檔案編碼為 UTF-8");
        }

        if (imported == 0) {
            throw new BusinessException("CSV 檔案內無有效員工資料列");
        }

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "EMPLOYEE_IMPORT_CSV", "EMP", "employees", "BATCH",
                "SUCCESS", null, "批次匯入員工名冊共 " + imported + " 筆");
        return imported;
    }

    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }

    @Transactional
    public EmployeeSummaryDto updateEmployee(Long employeeId, EmployeeSaveRequest req) {
        Employee emp = employeeRepository.findByIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的員工資料"));

        if (EmploymentStatus.isSeparatedCode(emp.getEmploymentStatus())) {
            throw new BusinessException("已離退人員之主檔已結案封存，無法直接變更");
        }

        String requestedEmpNo = trimToNull(req.employeeNo());
        if (requestedEmpNo != null && !requestedEmpNo.equalsIgnoreCase(emp.getEmployeeNo())) {
            throw new BusinessException("員工編號於建檔後不可變更");
        }
        String empNo = emp.getEmployeeNo();

        LocalDate effectiveHireDate = emp.getHireDate();
        if (req.hireDate() != null && !Objects.equals(emp.getHireDate(), req.hireDate())) {
            if (!"PENDING_ONBOARD".equalsIgnoreCase(emp.getEmploymentStatus())) {
                throw new BusinessException("員工已正式報到，到職日期不可修改（以免影響年資起算）");
            }
            effectiveHireDate = req.hireDate();
        }

        String email = req.email().trim().toLowerCase();
        String cardUid = req.cardUid() != null ? trimToNull(req.cardUid()) : emp.getCardUid();
        String status = req.employmentStatus().trim().toUpperCase();

        if (!EmploymentStatus.HR_EDITABLE_CODES.contains(status)) {
            throw new BusinessException("請選擇有效的在職狀態（正式離職或退休請透過離職審核作業辦理）");
        }
        if (employeeRepository.existsByEmailIgnoreCaseAndEmployeeIdNot(email, employeeId)) {
            throw new BusinessException("電子郵件「" + email + "」已被其他員工使用");
        }
        if (cardUid != null && employeeRepository.existsByCardUidIgnoreCaseAndEmployeeIdNot(cardUid, employeeId)) {
            throw new BusinessException("卡號「" + cardUid + "」已被其他員工綁定");
        }

        Department oldDept = emp.getDepartment();
        Position oldPos = emp.getPosition();
        Employee oldMgr = emp.getManager();

        boolean deptChanged = !Objects.equals(oldDept.getDepartmentId(), req.departmentId());
        boolean posChanged = !Objects.equals(oldPos.getPositionId(), req.positionId());
        Long oldMgrId = oldMgr != null ? oldMgr.getEmployeeId() : null;
        boolean mgrChanged = !Objects.equals(oldMgrId, req.managerId());

        Department newDept = deptChanged ? getActiveDepartment(req.departmentId()) : oldDept;
        Position newPos = posChanged ? getActivePosition(req.positionId()) : oldPos;
        Employee newMgr = resolveAndValidateManager(employeeId, req.managerId());

        if (deptChanged || posChanged || mgrChanged) {
            String changeType = resolveChangeType(req.changeType(), deptChanged, posChanged);
            EmployeeJobHistory history = new EmployeeJobHistory();
            history.setEmployee(emp);
            history.setChangeType(changeType);
            history.setEffectiveDate(req.effectiveDate() != null ? req.effectiveDate() : LocalDate.now());
            history.setOldDepartment(oldDept);
            history.setNewDepartment(newDept);
            history.setOldPosition(oldPos);
            history.setNewPosition(newPos);
            history.setOldManager(oldMgr);
            history.setNewManager(newMgr);
            history.setReason(trimToNull(req.changeReason()) != null ? req.changeReason().trim() : "職務調整");
            history.setChangedBy(currentUserProvider.getCurrentUserId());
            jobHistoryRepository.save(history);
        }

        String phone = trimToNull(req.phone());
        String gender = normalizeGender(req.gender());
        String emgName = trimToNull(req.emergencyContactName());
        String emgRel = trimToNull(req.emergencyContactRelation());
        String emgPhone = trimToNull(req.emergencyContactPhone());
        validatePhoneAndEmergencyContact(phone, emgName, emgRel, emgPhone);

        emp.setEmployeeNo(empNo);
        emp.setFullName(req.fullName().trim());
        if (gender != null) {
            emp.setGender(gender);
        }
        emp.setEmail(email);
        emp.setPhone(phone);
        emp.setDepartment(newDept);
        emp.setPosition(newPos);
        emp.setManager(newMgr);
        emp.setHireDate(effectiveHireDate);
        emp.setCardUid(cardUid);
        emp.setEmploymentStatus(status);
        emp.setEmergencyContactName(emgName);
        emp.setEmergencyContactRelation(emgRel);
        emp.setEmergencyContactPhone(emgPhone);

        Employee saved = employeeRepository.save(emp);
        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "EMPLOYEE_UPDATE", "EMP", "employees", String.valueOf(saved.getEmployeeId()),
                "SUCCESS", null, "更新員工資料：" + saved.getEmployeeNo());

        return toSummary(saved);
    }

    @Transactional
    public EmployeeSummaryDto updateMyProfile(EmployeeSelfProfileUpdateRequest req) {
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId == null) {
            throw new BusinessException("目前帳號未關聯員工資料，無法更新個人聯絡資訊");
        }
        Employee emp = employeeRepository.findByIdWithDetails(currentEmpId)
                .orElseThrow(() -> new ResourceNotFoundException("查無員工基本資料"));

        String phone = trimToNull(req.phone());
        String emgName = trimToNull(req.emergencyContactName());
        String emgRel = trimToNull(req.emergencyContactRelation());
        String emgPhone = trimToNull(req.emergencyContactPhone());
        validatePhoneAndEmergencyContact(phone, emgName, emgRel, emgPhone);

        emp.setPhone(phone);
        emp.setEmergencyContactName(emgName);
        emp.setEmergencyContactRelation(emgRel);
        emp.setEmergencyContactPhone(emgPhone);

        Employee saved = employeeRepository.save(emp);
        return toSummary(saved);
    }

    public Employee resolveAndValidateManager(Long selfEmployeeId, Long managerId) {
        if (managerId == null) {
            return null;
        }
        if (selfEmployeeId != null && selfEmployeeId.equals(managerId)) {
            throw new BusinessException("直屬主管不可設定為員工本人");
        }
        Employee targetManager = employeeRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的直屬主管資料"));

        if (EmploymentStatus.isSeparatedCode(targetManager.getEmploymentStatus())) {
            throw new BusinessException("無法指派已離退人員擔任直屬主管");
        }

        if (selfEmployeeId != null) {
            Set<Long> visited = new HashSet<>();
            visited.add(selfEmployeeId);
            Employee cursor = targetManager;
            while (cursor != null) {
                Long cursorId = cursor.getEmployeeId();
                if (!visited.add(cursorId)) {
                    throw new BusinessException("主管階層不可互相循環指派，請重新選擇直屬主管");
                }
                cursor = cursor.getManager() != null
                        ? employeeRepository.findById(cursor.getManager().getEmployeeId()).orElse(null)
                        : null;
            }
        }
        return targetManager;
    }

    private void assertCanReadEmployee(Employee target) {
        if (currentUserProvider.hasAuthority("EMPLOYEE_MANAGE")) {
            return;
        }
        DataScope scope = currentUserProvider.getDataScope("EMPLOYEE_READ");
        if (scope == DataScope.ALL) {
            return;
        }
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId != null && currentEmpId.equals(target.getEmployeeId())) {
            return;
        }
        if (scope == DataScope.ASSIGNED && currentEmpId != null) {
            Long selfDeptId = employeeRepository.findByIdWithDetails(currentEmpId)
                    .map(self -> self.getDepartment() != null ? self.getDepartment().getDepartmentId() : null)
                    .orElse(null);
            if (selfDeptId != null && target.getDepartment() != null
                    && selfDeptId.equals(target.getDepartment().getDepartmentId())) {
                return;
            }
            if (target.getManager() != null && currentEmpId.equals(target.getManager().getEmployeeId())) {
                return;
            }
        }
        if (scope == DataScope.DIRECT_REPORTS
                && currentEmpId != null
                && target.getManager() != null
                && currentEmpId.equals(target.getManager().getEmployeeId())) {
            return;
        }
        throw new ForbiddenOperationException("您未具備檢視此位員工詳細資料的權限");
    }

    private String normalizeGender(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.trim().toUpperCase();
        if ("MALE".equals(v) || "M".equals(v) || "男".equals(v)) {
            return "MALE";
        }
        if ("FEMALE".equals(v) || "F".equals(v) || "女".equals(v)) {
            return "FEMALE";
        }
        throw new BusinessException("性別請選擇男（MALE）或女（FEMALE）");
    }

    private void validatePhoneAndEmergencyContact(String phone, String emgName, String emgRel, String emgPhone) {
        if (phone != null && !phone.matches("^[0-9+\\-\\s()]{7,30}$")) {
            throw new BusinessException("聯絡電話格式不正確");
        }
        boolean anyEmg = emgName != null || emgRel != null || emgPhone != null;
        boolean allEmg = emgName != null && emgRel != null && emgPhone != null;
        if (anyEmg && !allEmg) {
            throw new BusinessException("填寫緊急聯絡人時，請完整填妥姓名、關係與聯絡電話三項欄位");
        }
        if (emgPhone != null && !emgPhone.matches("^[0-9+\\-\\s()]{7,30}$")) {
            throw new BusinessException("緊急聯絡人電話格式不正確");
        }
    }

    private EmployeeSummaryDto toSummary(Employee emp) {
        return EmployeeMapper.toEmployeeSummaryDto(
                emp,
                avatarStorageService.resolveEmployeeAvatarUrl(emp.getEmployeeId())
        );
    }

    private Department getActiveDepartment(Long departmentId) {
        Department dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的部門資料"));
        if (!Boolean.TRUE.equals(dept.getIsActive())) {
            throw new BusinessException("所選部門「" + dept.getDepartmentName() + "」目前已停用，請選擇啟用中的部門");
        }
        return dept;
    }

    private Position getActivePosition(Long positionId) {
        Position pos = positionRepository.findById(positionId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的職位資料"));
        if (!Boolean.TRUE.equals(pos.getIsActive())) {
            throw new BusinessException("所選職位「" + pos.getPositionName() + "」目前已停用，請選擇啟用中的職位");
        }
        return pos;
    }

    private String resolveChangeType(String requestedType, boolean deptChanged, boolean posChanged) {
        if (requestedType != null) {
            String upper = requestedType.trim().toUpperCase();
            if (VALID_CHANGE_TYPES.contains(upper)) {
                return upper;
            }
        }
        if (deptChanged || posChanged) {
            return "TRANSFER";
        }
        return "MANAGER_CHANGE";
    }

    private void validateNumericEmployeeNo(String empNo) {
        if (empNo == null || !empNo.matches("^\\d+$")) {
            throw new BusinessException("員工編號僅限純數字格式");
        }
    }

    private String trimToNull(String val) {
        if (val == null || val.isBlank()) {
            return null;
        }
        return val.trim();
    }
}
