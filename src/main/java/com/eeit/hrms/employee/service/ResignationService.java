package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ForbiddenOperationException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.ResignationDto;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.EmployeeJobHistory;
import com.eeit.hrms.employee.entity.ResignationRequest;
import com.eeit.hrms.employee.repository.EmployeeJobHistoryRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.ResignationRequestRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ResignationService {

    private final ResignationRequestRepository resignationRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeJobHistoryRepository jobHistoryRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AvatarStorageService avatarStorageService;
    private final AuditLogService auditLogService;

    public ResignationService(ResignationRequestRepository resignationRepository,
                              EmployeeRepository employeeRepository,
                              EmployeeJobHistoryRepository jobHistoryRepository,
                              UserAccountRepository userAccountRepository,
                              CurrentUserProvider currentUserProvider,
                              AvatarStorageService avatarStorageService,
                              AuditLogService auditLogService) {
        this.resignationRepository = resignationRepository;
        this.employeeRepository = employeeRepository;
        this.jobHistoryRepository = jobHistoryRepository;
        this.userAccountRepository = userAccountRepository;
        this.currentUserProvider = currentUserProvider;
        this.avatarStorageService = avatarStorageService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ResignationDto> findVisibleRequests() {
        DataScope reviewScope = currentUserProvider.getDataScope("RESIGNATION_REVIEW");
        if (currentUserProvider.hasAuthority("RESIGNATION_EXECUTE")
                || reviewScope == DataScope.ALL) {
            return resignationRepository.findAllWithEmployeeDetails()
                    .stream()
                    .map(this::toDto)
                    .toList();
        }
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId == null) {
            return List.of();
        }
        if (currentUserProvider.hasAuthority("RESIGNATION_REVIEW")) {
            if (reviewScope == DataScope.ASSIGNED) {
                Long selfDeptId = employeeRepository.findByIdWithDetails(currentEmpId)
                        .map(self -> self.getDepartment() != null ? self.getDepartment().getDepartmentId() : null)
                        .orElse(null);
                return resignationRepository.findAllWithEmployeeDetails()
                        .stream()
                        .filter(r -> {
                            Employee e = r.getEmployee();
                            if (e == null) return false;
                            return currentEmpId.equals(e.getEmployeeId())
                                    || (e.getManager() != null && currentEmpId.equals(e.getManager().getEmployeeId()))
                                    || (selfDeptId != null && e.getDepartment() != null
                                    && selfDeptId.equals(e.getDepartment().getDepartmentId()));
                        })
                        .map(this::toDto)
                        .toList();
            }
            return resignationRepository.findByManagerOrSelfWithDetails(currentEmpId)
                    .stream()
                    .map(this::toDto)
                    .toList();
        }
        return resignationRepository.findByEmployeeIdWithDetails(currentEmpId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ResignationDto submitMyResignation(ResignationDto.SubmitRequest req) {
        Long empId = currentUserProvider.getCurrentEmployeeId();
        if (empId == null) {
            throw new BusinessException("目前帳號未關聯員工資料，無法提交離職申請");
        }
        Employee emp = employeeRepository.findByIdWithDetails(empId)
                .orElseThrow(() -> new ResourceNotFoundException("查無員工基本資料"));

        if (EmploymentStatus.isSeparatedCode(emp.getEmploymentStatus())) {
            throw new BusinessException("此員工檔案已辦理離職或退休結案");
        }
        if (req.expectedLastDay().isBefore(LocalDate.now())) {
            throw new BusinessException("預計最後在職日不可早於今日");
        }
        if (req.expectedLastDay().isBefore(emp.getHireDate())) {
            throw new BusinessException("預計最後在職日不可早於到職日期 (" + emp.getHireDate() + ")");
        }
        if (resignationRepository.existsByEmployee_EmployeeIdAndStatusIn(empId, Set.of("PENDING", "APPROVED"))) {
            throw new BusinessException("您已有一筆審核中或待辦理生效的離職申請，請勿重複送出");
        }

        ResignationRequest entity = new ResignationRequest();
        entity.setEmployee(emp);
        entity.setResignationType(req.resignationType().trim().toUpperCase());
        entity.setExpectedLastDay(req.expectedLastDay());
        entity.setReason(req.reason().trim());
        entity.setHandoverNotes(req.handoverNotes() != null && !req.handoverNotes().isBlank()
                ? req.handoverNotes().trim() : null);
        entity.setStatus("PENDING");

        ResignationRequest saved = resignationRepository.save(entity);
        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "RESIGNATION_SUBMIT", "EMP", "resignation_requests", String.valueOf(saved.getRequestId()),
                "SUCCESS", null, "送出離職申請：" + emp.getEmployeeNo());
        return toDto(saved);
    }

    @Transactional
    public ResignationDto cancelMyResignation(Long requestId) {
        ResignationRequest req = resignationRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的離職申請單"));
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId == null || !currentEmpId.equals(req.getEmployee().getEmployeeId())) {
            throw new ForbiddenOperationException("僅能撤回本人提交的離職申請單");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BusinessException("僅限待主管審核狀態的申請單可辦理撤回");
        }
        req.setStatus("CANCELLED");
        return toDto(resignationRepository.save(req));
    }

    @Transactional
    public ResignationDto reviewResignation(Long requestId, ResignationDto.ReviewRequest reviewReq) {
        if (!currentUserProvider.hasAuthority("RESIGNATION_REVIEW")) {
            throw new ForbiddenOperationException("您未具備審核離職申請的權限");
        }
        ResignationRequest req = resignationRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的離職申請單"));

        if (!"PENDING".equals(req.getStatus())) {
            throw new BusinessException("此離職申請單已完成審核，無法重複簽核");
        }

        Employee applicant = req.getEmployee();
        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId != null && currentEmpId.equals(applicant.getEmployeeId())) {
            throw new ForbiddenOperationException("無法審核本人提交的離職申請");
        }

        DataScope scope = currentUserProvider.getDataScope("RESIGNATION_REVIEW");
        boolean isAllScope = (scope == DataScope.ALL);
        boolean isDirectManager = applicant.getManager() != null
                && currentEmpId != null
                && currentEmpId.equals(applicant.getManager().getEmployeeId());
        boolean isAssignedDeptManager = false;
        if (scope == DataScope.ASSIGNED && currentEmpId != null && applicant.getDepartment() != null) {
            Long selfDeptId = employeeRepository.findByIdWithDetails(currentEmpId)
                    .map(self -> self.getDepartment() != null ? self.getDepartment().getDepartmentId() : null)
                    .orElse(null);
            isAssignedDeptManager = selfDeptId != null
                    && selfDeptId.equals(applicant.getDepartment().getDepartmentId());
        }

        if (!isAllScope && !isDirectManager && !isAssignedDeptManager) {
            throw new ForbiddenOperationException("您非該名同仁之直屬或所屬部門主管，無法審核此申請單");
        }

        String decision = reviewReq.decision().trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new BusinessException("請選擇有效的簽核結果");
        }
        if ("REJECTED".equals(decision) && (reviewReq.reviewComment() == null || reviewReq.reviewComment().isBlank())) {
            throw new BusinessException("駁回申請時請填寫駁回原因");
        }

        req.setStatus(decision);
        req.setReviewedBy(currentUserProvider.getCurrentUserId());
        req.setReviewedAt(LocalDateTime.now());
        req.setReviewComment(reviewReq.reviewComment() != null && !reviewReq.reviewComment().isBlank()
                ? reviewReq.reviewComment().trim() : null);

        if ("APPROVED".equals(decision) && !EmploymentStatus.isSeparatedCode(applicant.getEmploymentStatus())) {
            applicant.setEmploymentStatus(EmploymentStatus.RESIGNING.name());
            employeeRepository.save(applicant);
        }

        ResignationRequest saved = resignationRepository.save(req);
        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "RESIGNATION_REVIEW", "EMP", "resignation_requests", String.valueOf(saved.getRequestId()),
                "SUCCESS", null, "審核離職申請：" + decision + " (" + applicant.getEmployeeNo() + ")");
        return toDto(saved);
    }

    @Transactional
    public ResignationDto executeTermination(Long requestId, ResignationDto.ExecuteTerminationRequest execReq) {
        if (!currentUserProvider.hasAuthority("RESIGNATION_EXECUTE")) {
            throw new ForbiddenOperationException("您未具備辦理離職生效作業的權限");
        }
        ResignationRequest req = resignationRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的離職申請單"));

        if (!"APPROVED".equals(req.getStatus())) {
            throw new BusinessException("僅限主管已核准的離職申請單可辦理離職生效作業");
        }

        Employee emp = req.getEmployee();
        LocalDate termDate = (execReq != null && execReq.actualTerminationDate() != null)
                ? execReq.actualTerminationDate()
                : req.getExpectedLastDay();

        if (termDate.isBefore(emp.getHireDate())) {
            throw new BusinessException("離職生效日不可早於員工到職日 (" + emp.getHireDate() + ")");
        }

        boolean isRetirement = "RETIREMENT".equalsIgnoreCase(req.getResignationType());
        String finalEmpStatus = isRetirement ? EmploymentStatus.RETIRED.name() : EmploymentStatus.TERMINATED.name();

        EmployeeJobHistory termHistory = new EmployeeJobHistory();
        termHistory.setEmployee(emp);
        termHistory.setChangeType("TERMINATION");
        termHistory.setEffectiveDate(termDate);
        termHistory.setOldDepartment(emp.getDepartment());
        termHistory.setOldPosition(emp.getPosition());
        termHistory.setOldManager(emp.getManager());
        termHistory.setReason((isRetirement ? "辦理退休生效（單號 #" : "辦理離職生效（單號 #") + req.getRequestId() + "）");
        termHistory.setChangedBy(currentUserProvider.getCurrentUserId());
        jobHistoryRepository.save(termHistory);

        emp.setEmploymentStatus(finalEmpStatus);
        emp.setTerminationDate(termDate);
        emp.setCardUid(null);
        employeeRepository.save(emp);

        userAccountRepository.findByEmployee_EmployeeId(emp.getEmployeeId()).ifPresent(account -> {
            account.setIsActive(false);
            account.bumpSecurityVersion();
            userAccountRepository.save(account);
        });

        req.setStatus("COMPLETED");
        ResignationRequest saved = resignationRepository.save(req);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "RESIGNATION_EXECUTE_TERMINATE", "EMP", "employees", String.valueOf(emp.getEmployeeId()),
                "SUCCESS", null, "完成離職生效作業：" + emp.getEmployeeNo() + " (" + finalEmpStatus + ")");

        return toDto(saved);
    }

    private ResignationDto toDto(ResignationRequest r) {
        Long empId = r.getEmployee() != null ? r.getEmployee().getEmployeeId() : null;
        return EmployeeMapper.toResignationDto(r, avatarStorageService.resolveEmployeeAvatarUrl(empId));
    }
}
