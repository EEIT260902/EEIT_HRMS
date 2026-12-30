package com.eeit.hrms.security.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.service.AuditLogService;
import com.eeit.hrms.security.service.HrmsUserDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasswordSelfServiceController {

    private final CurrentUserProvider currentUserProvider;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final HrmsUserDetailsService userDetailsService;
    private final AuditLogService auditLogService;

    public PasswordSelfServiceController(CurrentUserProvider currentUserProvider,
                                         UserAccountRepository userAccountRepository,
                                         PasswordEncoder passwordEncoder,
                                         HrmsUserDetailsService userDetailsService,
                                         AuditLogService auditLogService) {
        this.currentUserProvider = currentUserProvider;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.userDetailsService = userDetailsService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/api/common/password/change")
    @Transactional
    public ApiResponse<Void> changeMyPassword(@Valid @RequestBody ChangePasswordRequest req,
                                              HttpServletRequest httpRequest) {
        Long userId = currentUserProvider.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("請先登入系統");
        }
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new BusinessException("新密碼與確認新密碼不一致");
        }
        if (req.currentPassword().equals(req.newPassword())) {
            throw new BusinessException("新密碼不可與目前密碼相同");
        }

        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("查無目前登入帳號資料"));

        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            auditLogService.record(userId, "USER_SELF_PASSWORD_FAIL", "SEC",
                    "user_accounts", String.valueOf(userId), "FAILURE",
                    httpRequest.getRemoteAddr(), "自行變更密碼時原密碼驗證未通過");
            throw new BusinessException("目前密碼輸入不正確，請重新確認");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword().trim()));
        user.setMustChangePassword(false);
        user.bumpSecurityVersion();
        userAccountRepository.saveAndFlush(user);

        UserDetails refreshed = userDetailsService.loadUserByUsername(user.getUsername());
        UsernamePasswordAuthenticationToken newAuth = new UsernamePasswordAuthenticationToken(
                refreshed, null, refreshed.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(newAuth);
        SecurityContextHolder.setContext(context);
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        }

        auditLogService.record(userId, "USER_SELF_PASSWORD_CHANGE", "SEC",
                "user_accounts", String.valueOf(userId), "SUCCESS",
                httpRequest.getRemoteAddr(), "使用者完成登入密碼變更：" + user.getUsername());

        return ApiResponse.okMessage("登入密碼已更新完成");
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "請輸入目前密碼")
            String currentPassword,

            @NotBlank(message = "請輸入新密碼")
            @Size(min = 6, max = 100, message = "新密碼長度至少需 6 個字元")
            String newPassword,

            @NotBlank(message = "請再次輸入確認新密碼")
            String confirmPassword
    ) {
    }
}
