package com.eeit.hrms.common.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.dto.NotificationItemDto;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.entity.ResignationRequest;
import com.eeit.hrms.employee.repository.ResignationRequestRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.security.entity.UserPermissionGrant;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.service.SensitivePermissionService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class NotificationCenterService {

    private final CurrentUserProvider currentUserProvider;
    private final EmployeeQueryService employeeQueryService;
    private final ResignationRequestRepository resignationRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserPermissionGrantRepository grantRepository;
    private final SensitivePermissionService sensitivePermissionService;
    private final ObjectProvider<NotificationCenterProvider> externalProviders;

    public NotificationCenterService(CurrentUserProvider currentUserProvider,
                                     EmployeeQueryService employeeQueryService,
                                     ResignationRequestRepository resignationRepository,
                                     UserAccountRepository userAccountRepository,
                                     UserPermissionGrantRepository grantRepository,
                                     SensitivePermissionService sensitivePermissionService,
                                     ObjectProvider<NotificationCenterProvider> externalProviders) {
        this.currentUserProvider = currentUserProvider;
        this.employeeQueryService = employeeQueryService;
        this.resignationRepository = resignationRepository;
        this.userAccountRepository = userAccountRepository;
        this.grantRepository = grantRepository;
        this.sensitivePermissionService = sensitivePermissionService;
        this.externalProviders = externalProviders;
    }

    @Transactional(readOnly = true)
    public List<NotificationItemDto> buildNotificationsForCurrentUser(CurrentUserPrincipal principal) {
        if (principal == null) {
            return List.of();
        }
        List<NotificationItemDto> items = new ArrayList<>();
        Long userId = principal.getUserId();
        Long empId = principal.getEmployeeId();
        EmployeeSummaryDto selfEmp = empId != null
                ? employeeQueryService.findEmployeeById(empId).orElse(null)
                : null;

        if (currentUserProvider.hasAuthority("USER_MANAGE") || currentUserProvider.hasAuthority("ROLE_MANAGE")) {
            long actionableSensitive = sensitivePermissionService.countActionableRequests();
            if (actionableSensitive > 0) {
                items.add(new NotificationItemDto(
                        "sec-sensitive-" + actionableSensitive,
                        "權限覆核",
                        "待處理敏感權限申請（" + actionableSensitive + " 件）",
                        "請前往雙人覆核頁面處理。",
                        "/admin/sensitive-requests",
                        "warning",
                        "bi-shield-exclamation"
                ));
            }
        }
        if (currentUserProvider.hasAuthority("USER_MANAGE")) {
            long lockedAccounts = userAccountRepository.countByAccountLockedTrue();
            if (lockedAccounts > 0) {
                items.add(new NotificationItemDto(
                        "sec-locked-" + lockedAccounts,
                        "帳號安全",
                        "鎖定帳號待處理（" + lockedAccounts + " 戶）",
                        "確認身分後可協助解除鎖定。",
                        "/admin/users",
                        "danger",
                        "bi-person-lock"
                ));
            }
        }

        if (currentUserProvider.hasAuthority("RESIGNATION_REVIEW")) {
            DataScope reviewScope = currentUserProvider.getDataScope("RESIGNATION_REVIEW");
            long pendingResign = 0;
            if (currentUserProvider.hasAuthority("RESIGNATION_EXECUTE") || reviewScope == DataScope.ALL) {
                pendingResign = resignationRepository.countByStatus("PENDING");
            } else if (reviewScope == DataScope.ASSIGNED && empId != null) {
                Long deptId = selfEmp != null ? selfEmp.departmentId() : null;
                pendingResign = resignationRepository.countByAssignedScopeAndStatus(empId, deptId, "PENDING");
            } else if (reviewScope == DataScope.DIRECT_REPORTS && empId != null) {
                pendingResign = resignationRepository.countByEmployee_Manager_EmployeeIdAndStatus(empId, "PENDING");
            }
            if (pendingResign > 0) {
                items.add(new NotificationItemDto(
                        "hr-resign-review-" + pendingResign,
                        "離職簽核",
                        "待審核離職申請（" + pendingResign + " 件）",
                        "請確認預計最後在職日與交接安排。",
                        "/employee/resignations",
                        "warning",
                        "bi-clipboard2-pulse"
                ));
            }
        }
        if (currentUserProvider.hasAuthority("RESIGNATION_EXECUTE")) {
            long approvedResign = resignationRepository.countByStatus("APPROVED");
            if (approvedResign > 0) {
                items.add(new NotificationItemDto(
                        "hr-resign-exec-" + approvedResign,
                        "人事待辦",
                        "待辦理離職作業（" + approvedResign + " 件）",
                        "請於最後在職日辦理離職與帳號停用。",
                        "/employee/resignations",
                        "danger",
                        "bi-person-dash"
                ));
            }
        }

        if (empId != null) {
            List<ResignationRequest> myRequests = resignationRepository.findByEmployeeIdWithDetails(empId);
            if (!myRequests.isEmpty()) {
                ResignationRequest latest = myRequests.get(0);
                if ("APPROVED".equals(latest.getStatus())) {
                    items.add(new NotificationItemDto(
                            "self-resign-approved-" + latest.getRequestId(),
                            "申請進度",
                            "離職申請已核准",
                            "預計最後在職日：" + latest.getExpectedLastDay() + "，請完成交接。",
                            "/employee/resignations",
                            "info",
                            "bi-check2-circle"
                    ));
                } else if ("REJECTED".equals(latest.getStatus())) {
                    items.add(new NotificationItemDto(
                            "self-resign-rejected-" + latest.getRequestId(),
                            "申請進度",
                            "離職申請已駁回",
                            "請檢視駁回原因。",
                            "/employee/resignations",
                            "warning",
                            "bi-exclamation-circle"
                    ));
                }
            }

            if (selfEmp != null && (selfEmp.emergencyContactPhone() == null || selfEmp.emergencyContactPhone().isBlank())) {
                items.add(new NotificationItemDto(
                        "self-emg-contact-" + empId,
                        "個人提醒",
                        "請補齊緊急聯絡人",
                        "請至個人資料維護填寫緊急聯絡人與電話。",
                        "/employee/profile",
                        "info",
                        "bi-person-vcard"
                ));
            }
        }

        if (principal.isMustChangePassword()) {
            items.add(new NotificationItemDto(
                    "self-must-chg-pwd-" + userId,
                    "帳號安全",
                    "請變更初始密碼",
                    "首次登入請立即設定新密碼。",
                    empId != null ? "/employee/profile" : "/admin",
                    "warning",
                    "bi-shield-lock"
            ));
        }

        if (userId != null) {
            List<UserPermissionGrant> activeGrants = grantRepository.findEffectiveGrants(userId, LocalDateTime.now());
            if (!activeGrants.isEmpty()) {
                items.add(new NotificationItemDto(
                        "self-grant-" + activeGrants.size() + "-" + activeGrants.get(0).getGrantId(),
                        "權限通知",
                        "生效中限期授權（" + activeGrants.size() + " 項）",
                        "臨時授權到期後將自動收回。",
                        empId != null ? "/" : "/admin",
                        "info",
                        "bi-key"
                ));
            }
        }

        for (NotificationCenterProvider provider : externalProviders) {
            List<NotificationItemDto> ext = provider.provideNotifications(principal);
            if (ext != null && !ext.isEmpty()) {
                items.addAll(ext);
            }
        }

        return items;
    }
}
