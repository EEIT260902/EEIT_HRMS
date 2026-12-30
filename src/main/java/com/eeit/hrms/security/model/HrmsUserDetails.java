package com.eeit.hrms.security.model;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class HrmsUserDetails implements UserDetails, CurrentUserPrincipal {

    private final Long userId;
    private final Long employeeId;
    private final String username;
    private final String passwordHash;
    private final String displayName;
    private final boolean active;
    private final boolean accountNonLocked;
    private final Integer securityVersion;
    private final boolean mustChangePassword;
    private final Set<String> roleNames;
    private final Map<String, DataScope> permissionScopes;
    private final Set<GrantedAuthority> authorities;

    public HrmsUserDetails(Long userId,
                           Long employeeId,
                           String username,
                           String passwordHash,
                           String displayName,
                           boolean active,
                           boolean accountNonLocked,
                           Integer securityVersion,
                           Set<String> roleNames,
                           Map<String, DataScope> permissionScopes,
                           Set<GrantedAuthority> authorities) {
        this(userId, employeeId, username, passwordHash, displayName,
                active, accountNonLocked, securityVersion, false,
                roleNames, permissionScopes, authorities);
    }

    public HrmsUserDetails(Long userId,
                           Long employeeId,
                           String username,
                           String passwordHash,
                           String displayName,
                           boolean active,
                           boolean accountNonLocked,
                           Integer securityVersion,
                           boolean mustChangePassword,
                           Set<String> roleNames,
                           Map<String, DataScope> permissionScopes,
                           Set<GrantedAuthority> authorities) {
        this.userId = userId;
        this.employeeId = employeeId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.active = active;
        this.accountNonLocked = accountNonLocked;
        this.securityVersion = securityVersion;
        this.mustChangePassword = mustChangePassword;
        this.roleNames = Collections.unmodifiableSet(roleNames);
        this.permissionScopes = Collections.unmodifiableMap(permissionScopes);
        this.authorities = Collections.unmodifiableSet(authorities);
    }

    @Override
    public Long getUserId() {
        return userId;
    }

    @Override
    public Long getEmployeeId() {
        return employeeId;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public Integer getSecurityVersion() {
        return securityVersion;
    }

    @Override
    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    @Override
    public Set<String> getRoleNames() {
        return roleNames;
    }

    @Override
    public Map<String, DataScope> getPermissionScopes() {
        return permissionScopes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
