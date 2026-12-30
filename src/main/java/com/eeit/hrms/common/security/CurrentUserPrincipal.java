package com.eeit.hrms.common.security;

import com.eeit.hrms.common.dto.DataScope;

import java.util.Map;
import java.util.Set;

public interface CurrentUserPrincipal {

    Long getUserId();

    Long getEmployeeId();

    String getUsername();

    String getDisplayName();

    Integer getSecurityVersion();

    default boolean isMustChangePassword() {
        return false;
    }

    Set<String> getRoleNames();

    Map<String, DataScope> getPermissionScopes();
}
