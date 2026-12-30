package com.eeit.hrms.security.service;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.security.entity.Role;
import com.eeit.hrms.security.entity.RolePermission;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.entity.UserPermissionGrant;
import com.eeit.hrms.security.entity.UserRole;
import com.eeit.hrms.security.model.HrmsUserDetails;
import com.eeit.hrms.security.repository.RolePermissionRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.repository.UserRoleRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class HrmsUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserPermissionGrantRepository grantRepository;

    public HrmsUserDetailsService(UserAccountRepository userAccountRepository,
                                  UserRoleRepository userRoleRepository,
                                  RolePermissionRepository rolePermissionRepository,
                                  UserPermissionGrantRepository grantRepository) {
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.grantRepository = grantRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserAccount user = userAccountRepository.findByUsernameWithEmployee(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("帳號或密碼錯誤"));

        boolean nonLocked = !Boolean.TRUE.equals(user.getAccountLocked())
                || (user.getLockedUntil() != null && user.getLockedUntil().isBefore(LocalDateTime.now()));

        List<UserRole> userRoles = userRoleRepository.findActiveRolesByUserId(user.getUserId());
        Set<Long> roleIds = new LinkedHashSet<>();
        Set<String> roleNames = new LinkedHashSet<>();
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        for (UserRole ur : userRoles) {
            Role r = ur.getRole();
            roleIds.add(r.getRoleId());
            roleNames.add(r.getRoleName());
            authorities.add(new SimpleGrantedAuthority("ROLE_" + r.getRoleCode()));
        }

        Map<String, DataScope> permissionScopes = new LinkedHashMap<>();
        if (!roleIds.isEmpty()) {
            List<RolePermission> rps = rolePermissionRepository.findActiveByRoleIds(roleIds);
            for (RolePermission rp : rps) {
                String code = rp.getPermission().getPermissionCode();
                DataScope scope = parseScope(rp.getDataScope());
                authorities.add(new SimpleGrantedAuthority(code));
                permissionScopes.merge(code, scope, DataScope::max);
            }
        }

        List<UserPermissionGrant> grants = grantRepository.findEffectiveGrants(user.getUserId(), LocalDateTime.now());
        for (UserPermissionGrant g : grants) {
            String code = g.getPermission().getPermissionCode();
            DataScope scope = parseScope(g.getDataScope());
            authorities.add(new SimpleGrantedAuthority(code));
            permissionScopes.merge(code, scope, DataScope::max);
        }

        Long empId = user.getEmployee() != null ? user.getEmployee().getEmployeeId() : null;
        boolean empWorking = user.getEmployee() == null
                || !EmploymentStatus.isSeparatedCode(user.getEmployee().getEmploymentStatus());
        String displayName = user.getEmployee() != null
                ? user.getEmployee().getFullName()
                : user.getUsername() + " (系統管理員)";

        return new HrmsUserDetails(
                user.getUserId(),
                empId,
                user.getUsername(),
                user.getPasswordHash(),
                displayName,
                Boolean.TRUE.equals(user.getIsActive()) && empWorking,
                nonLocked,
                user.getSecurityVersion(),
                Boolean.TRUE.equals(user.getMustChangePassword()),
                roleNames,
                permissionScopes,
                authorities
        );
    }

    private DataScope parseScope(String raw) {
        try {
            return DataScope.valueOf(raw);
        } catch (Exception ex) {
            return DataScope.SELF;
        }
    }
}
