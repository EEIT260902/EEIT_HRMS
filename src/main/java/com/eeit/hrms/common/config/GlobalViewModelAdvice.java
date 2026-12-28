package com.eeit.hrms.common.config;

import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.util.AvatarStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class GlobalViewModelAdvice {

    private final CurrentUserProvider currentUserProvider;
    private final AvatarStorageService avatarStorageService;

    public GlobalViewModelAdvice(CurrentUserProvider currentUserProvider,
                                 AvatarStorageService avatarStorageService) {
        this.currentUserProvider = currentUserProvider;
        this.avatarStorageService = avatarStorageService;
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
        model.addAttribute("currentAvatarUrl",
                avatarStorageService.resolveAccountAvatarUrl(principal.getUserId(), principal.getEmployeeId()));
        if (principal.getRoleNames() != null && !principal.getRoleNames().isEmpty()) {
            model.addAttribute("currentRoleSummary", String.join(" / ", principal.getRoleNames()));
        }
    }
}
