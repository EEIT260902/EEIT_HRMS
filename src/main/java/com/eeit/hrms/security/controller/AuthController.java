package com.eeit.hrms.security.controller;

import com.eeit.hrms.common.security.CurrentUserProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class AuthController {

    private final CurrentUserProvider currentUserProvider;

    public AuthController(CurrentUserProvider currentUserProvider) {
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/login")
    public String employeeLoginPage() {
        if (currentUserProvider.getCurrentUserId() != null) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @GetMapping("/admin/login")
    public String adminLoginPage() {
        if (currentUserProvider.getCurrentUserId() != null) {
            if (currentUserProvider.hasAuthority("ROLE_SYS_ADMIN")) {
                return "redirect:/admin";
            }
            return "redirect:/";
        }
        return "auth/admin-login";
    }

    @RequestMapping("/auth/403")
    public String accessDeniedPage(HttpServletRequest request, Model model) {
        Object deniedUri = request.getAttribute("deniedUri");
        if (deniedUri != null) {
            model.addAttribute("deniedUri", deniedUri.toString());
        }
        return "auth/403";
    }
}
