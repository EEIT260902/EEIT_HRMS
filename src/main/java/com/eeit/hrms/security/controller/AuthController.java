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

    /**
     * 一般員工／主管／人資登入入口（禁止純系統管理員由此登入）。
     */
    @GetMapping("/login")
    public String employeeLoginPage() {
        if (currentUserProvider.getCurrentUserId() != null) {
            return "redirect:/";
        }
        return "auth/login";
    }

    /**
     * 系統管理員專屬登入入口（禁止一般員工由此登入）。
     */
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
