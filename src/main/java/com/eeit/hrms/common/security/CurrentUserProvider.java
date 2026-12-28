package com.eeit.hrms.common.security;

import com.eeit.hrms.common.dto.DataScope;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 全組統一登入者資訊提供者（模組 A/B/C/D 業務層統一注入此元件）。
 */
@Component
public class CurrentUserProvider {

    public Optional<CurrentUserPrincipal> getCurrentPrincipal() {
        Authentication auth = getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CurrentUserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public Long getCurrentUserId() {
        return getCurrentPrincipal()
                .map(CurrentUserPrincipal::getUserId)
                .orElse(null);
    }

    public Long getCurrentEmployeeId() {
        return getCurrentPrincipal()
                .map(CurrentUserPrincipal::getEmployeeId)
                .orElse(null);
    }

    public String getCurrentUsername() {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return null;
        }
        if (auth.getPrincipal() instanceof CurrentUserPrincipal principal) {
            return principal.getUsername();
        }
        return auth.getName();
    }

    public boolean hasAuthority(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        Authentication auth = getAuthentication();
        if (auth == null) {
            return false;
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (code.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    public DataScope getDataScope(String permissionCode) {
        return getCurrentPrincipal()
                .map(p -> p.getPermissionScopes().get(permissionCode))
                .orElse(null);
    }

    private Authentication getAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth;
    }
}
