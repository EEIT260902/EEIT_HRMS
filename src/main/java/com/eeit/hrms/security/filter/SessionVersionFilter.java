package com.eeit.hrms.security.filter;

import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.security.repository.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

public class SessionVersionFilter extends OncePerRequestFilter {

    private final UserAccountRepository userAccountRepository;

    public SessionVersionFilter(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/images/")
                || path.equals("/favicon.ico")
                || path.equals("/login")
                || path.equals("/admin/login");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CurrentUserPrincipal principal) {
            List<Object[]> rows = userAccountRepository.findSecuritySnapshotById(principal.getUserId());
            boolean valid = false;
            if (!rows.isEmpty()) {
                Object[] snapshot = rows.get(0);
                Boolean isActive = (Boolean) snapshot[0];
                Boolean accountLocked = (Boolean) snapshot[1];
                Integer dbVersion = (Integer) snapshot[2];
                valid = Boolean.TRUE.equals(isActive)
                        && !Boolean.TRUE.equals(accountLocked)
                        && Objects.equals(dbVersion, principal.getSecurityVersion());
            }

            if (!valid) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }

                String uri = request.getRequestURI();
                String accept = request.getHeader("Accept");
                boolean isApi = (uri != null && uri.startsWith("/api/"))
                        || (accept != null && accept.contains("application/json") && !accept.contains("text/html"));
                if (isApi) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"success\":false,\"message\":\"帳號狀態或權限已變更，請重新登入\",\"data\":null}");
                    return;
                }

                boolean isSysAdmin = auth.getAuthorities().stream()
                        .anyMatch(a -> "ROLE_SYS_ADMIN".equals(a.getAuthority()))
                        || principal.getEmployeeId() == null;
                String targetLogin = isSysAdmin ? "/admin/login?expired=true" : "/login?expired=true";
                response.sendRedirect(request.getContextPath() + targetLogin);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
