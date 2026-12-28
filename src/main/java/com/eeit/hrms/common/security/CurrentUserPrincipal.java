package com.eeit.hrms.common.security;

import com.eeit.hrms.common.dto.DataScope;

import java.util.Map;
import java.util.Set;

/**
 * 登入使用者 Principal 共用契約，讓各模組透過 CurrentUserProvider 取得登入者資訊而無須耦合 security 內部實作。
 */
public interface CurrentUserPrincipal {

    Long getUserId();

    Long getEmployeeId();

    String getUsername();

    String getDisplayName();

    Integer getSecurityVersion();

    Set<String> getRoleNames();

    Map<String, DataScope> getPermissionScopes();
}
