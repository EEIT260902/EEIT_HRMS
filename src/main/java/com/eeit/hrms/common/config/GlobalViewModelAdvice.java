package com.eeit.hrms.common.config;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.dto.NotificationItemDto;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.service.NotificationCenterService;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(annotations = Controller.class)
public class GlobalViewModelAdvice {

    private final CurrentUserProvider currentUserProvider;
    private final AvatarStorageService avatarStorageService;
    private final NotificationCenterService notificationCenterService;
    private final EmployeeQueryService employeeQueryService;

    public GlobalViewModelAdvice(CurrentUserProvider currentUserProvider,
                                 AvatarStorageService avatarStorageService,
                                 NotificationCenterService notificationCenterService,
                                 EmployeeQueryService employeeQueryService) {
        this.currentUserProvider = currentUserProvider;
        this.avatarStorageService = avatarStorageService;
        this.notificationCenterService = notificationCenterService;
        this.employeeQueryService = employeeQueryService;
    }

    @ModelAttribute
    public void populateCommonAttributes(HttpServletRequest request, Model model) {
        if (request != null) {
            model.addAttribute("currentUri", request.getRequestURI());
        }
        currentUserProvider.getCurrentPrincipal().ifPresent(principal -> populatePrincipal(principal, model));
    }

    private void populatePrincipal(CurrentUserPrincipal principal, Model model) {
        model.addAttribute("currentUserId", principal.getUserId());
        model.addAttribute("currentEmployeeId", principal.getEmployeeId());
        model.addAttribute("currentUsername", principal.getUsername());
        model.addAttribute("currentDisplayName", principal.getDisplayName());
        model.addAttribute("mustChangePassword", principal.isMustChangePassword());
        model.addAttribute("currentAvatarUrl",
                avatarStorageService.resolveAccountAvatarUrl(principal.getUserId(), principal.getEmployeeId()));
        if (principal.getRoleNames() != null && !principal.getRoleNames().isEmpty()) {
            model.addAttribute("currentRoleSummary", String.join(" / ", principal.getRoleNames()));
        }
        if (principal.getEmployeeId() != null) {
            employeeQueryService.findEmployeeById(principal.getEmployeeId()).ifPresent(emp -> {
                model.addAttribute("currentDepartmentName", emp.departmentName());
                model.addAttribute("currentPositionName", emp.positionName());
            });
        }

        boolean canManageEmp = currentUserProvider.hasAuthority("EMPLOYEE_MANAGE");
        DataScope empReadScope = currentUserProvider.getDataScope("EMPLOYEE_READ");
        String empViewMode;
        String empDirectoryTitle;
        if (canManageEmp || empReadScope == DataScope.ALL) {
            empViewMode = "HR";
            empDirectoryTitle = canManageEmp ? "員工資料管理" : "員工名冊查詢";
        } else if (empReadScope == DataScope.DIRECT_REPORTS || empReadScope == DataScope.ASSIGNED) {
            empViewMode = "TEAM";
            empDirectoryTitle = "團隊成員名冊";
        } else {
            empViewMode = "SELF";
            empDirectoryTitle = "個人任職查詢";
        }
        model.addAttribute("empViewMode", empViewMode);
        model.addAttribute("empDirectoryTitle", empDirectoryTitle);

        List<NotificationItemDto> notifications = notificationCenterService.buildNotificationsForCurrentUser(principal);
        model.addAttribute("topNotifications", notifications);
        model.addAttribute("topNotificationCount", notifications.size());
    }
}
