package com.eeit.hrms.security.config;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.security.filter.SessionVersionFilter;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.service.AuditLogService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   UserAccountRepository userAccountRepository,
                                                   AuditLogService auditLogService,
                                                   JsonMapper jsonMapper) throws Exception {
        SessionVersionFilter sessionVersionFilter = new SessionVersionFilter(userAccountRepository);

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico",
                                "/login", "/admin/login", "/error").permitAll()
                        .requestMatchers("/payroll/**", "/api/payroll/**").hasAnyAuthority("SALARY_READ", "SALARY_MANAGE")
                        .requestMatchers("/admin/**", "/api/admin/**").hasAnyAuthority("USER_READ", "USER_MANAGE", "ROLE_READ", "ROLE_MANAGE")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean isAdminPortal = "ADMIN".equalsIgnoreCase(request.getParameter("portalType"));
                            boolean isSysAdminAccount = isSysAdmin(authentication);
                            CurrentUserPrincipal principal = (authentication.getPrincipal() instanceof CurrentUserPrincipal p)
                                    ? p : null;

                            if (!isAdminPortal && isSysAdminAccount) {
                                rejectPortalMismatch(request, auditLogService, principal,
                                        "系統管理員請切換至管理員專屬入口登入");
                                response.sendRedirect(request.getContextPath() + "/login?error=true");
                                return;
                            }
                            if (isAdminPortal && !isSysAdminAccount) {
                                rejectPortalMismatch(request, auditLogService, principal,
                                        "一般員工與部門帳號請由員工登入入口登入");
                                response.sendRedirect(request.getContextPath() + "/admin/login?error=true");
                                return;
                            }

                            if (principal != null) {
                                userAccountRepository.findById(principal.getUserId()).ifPresent(acc -> {
                                    acc.setFailedLoginAttempts(0);
                                    acc.setAccountLocked(false);
                                    acc.setLockedUntil(null);
                                    acc.setLastLoginAt(LocalDateTime.now());
                                    userAccountRepository.save(acc);
                                });
                                auditLogService.record(principal.getUserId(), "AUTH_LOGIN", "SEC",
                                        "user_accounts", String.valueOf(principal.getUserId()),
                                        "SUCCESS", request.getRemoteAddr(),
                                        (isAdminPortal ? "[管理員入口] " : "[員工入口] ") + "登入成功: " + principal.getUsername());
                            }

                            String targetUrl = isAdminPortal ? "/admin" : "/";
                            response.sendRedirect(request.getContextPath() + targetUrl);
                        })
                        .failureHandler((request, response, exception) -> {
                            boolean isAdminPortal = "ADMIN".equalsIgnoreCase(request.getParameter("portalType"));
                            String username = request.getParameter("username");
                            if (username != null && !username.isBlank()) {
                                userAccountRepository.findByUsernameWithEmployee(username.trim()).ifPresent(acc -> {
                                    int attempts = (acc.getFailedLoginAttempts() == null ? 0 : acc.getFailedLoginAttempts()) + 1;
                                    acc.setFailedLoginAttempts(attempts);
                                    if (attempts >= 5) {
                                        acc.setAccountLocked(true);
                                        acc.setLockedUntil(LocalDateTime.now().plusMinutes(15));
                                    }
                                    userAccountRepository.save(acc);
                                });
                            }
                            auditLogService.record(null, "AUTH_LOGIN_FAIL", "SEC",
                                    "user_accounts", username, "FAILURE",
                                    request.getRemoteAddr(), "登入失敗: " + exception.getMessage());
                            request.getSession().setAttribute(WebAttributes.AUTHENTICATION_EXCEPTION, exception);
                            String failUrl = isAdminPortal ? "/admin/login?error=true" : "/login?error=true";
                            response.sendRedirect(request.getContextPath() + failUrl);
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            boolean wasSysAdmin = authentication != null && isSysAdmin(authentication);
                            String logoutTarget = wasSysAdmin ? "/admin/login?logout=true" : "/login?logout=true";
                            response.sendRedirect(request.getContextPath() + logoutTarget);
                        })
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            String uri = request.getRequestURI();
                            if (isApiRequest(request)) {
                                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(jsonMapper.writeValueAsString(
                                        ApiResponse.fail("尚未登入或工作階段已逾時，請重新登入")
                                ));
                            } else if (uri != null && uri.startsWith(request.getContextPath() + "/admin")) {
                                response.sendRedirect(request.getContextPath() + "/admin/login");
                            } else {
                                response.sendRedirect(request.getContextPath() + "/login");
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            Long actorId = null;
                            var auth = SecurityContextHolder.getContext().getAuthentication();
                            if (auth != null && auth.getPrincipal() instanceof CurrentUserPrincipal p) {
                                actorId = p.getUserId();
                            }
                            auditLogService.record(actorId, "ACCESS_DENIED", "SEC",
                                    "URI", request.getRequestURI(), "DENIED",
                                    request.getRemoteAddr(), "越權存取被攔截 (403): " + request.getRequestURI());

                            if (isApiRequest(request)) {
                                response.setStatus(HttpStatus.FORBIDDEN.value());
                                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(jsonMapper.writeValueAsString(
                                        ApiResponse.fail("您的帳號權限未涵蓋此項功能")
                                ));
                            } else {
                                response.setStatus(HttpStatus.FORBIDDEN.value());
                                request.setAttribute("deniedUri", request.getRequestURI());
                                RequestDispatcher dispatcher = request.getRequestDispatcher("/auth/403");
                                dispatcher.forward(request, response);
                            }
                        })
                )
                .addFilterAfter(sessionVersionFilter, SecurityContextHolderFilter.class);

        return http.build();
    }

    private boolean isSysAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        boolean hasAdminRole = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SYS_ADMIN".equals(a.getAuthority()));
        if (hasAdminRole) {
            return true;
        }
        return (authentication.getPrincipal() instanceof CurrentUserPrincipal p) && p.getEmployeeId() == null;
    }

    private void rejectPortalMismatch(HttpServletRequest request,
                                      AuditLogService auditLogService,
                                      CurrentUserPrincipal principal,
                                      String message) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(true);
        session.removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        session.setAttribute(WebAttributes.AUTHENTICATION_EXCEPTION, new BadCredentialsException(message));

        auditLogService.record(
                principal != null ? principal.getUserId() : null,
                "AUTH_PORTAL_MISMATCH", "SEC",
                "user_accounts", principal != null ? principal.getUsername() : null,
                "DENIED", request.getRemoteAddr(), message
        );
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return (uri != null && uri.startsWith("/api/"))
                || (accept != null && accept.contains("application/json") && !accept.contains("text/html"));
    }
}
