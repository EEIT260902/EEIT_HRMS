package com.eeit.hrms.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/**
 * 對應 role_permissions 複合主鍵 (role_id, permission_id, data_scope)。
 */
@Embeddable
public class RolePermissionId implements Serializable {

    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "permission_id")
    private Long permissionId;

    @Column(name = "data_scope", nullable = false, length = 20)
    private String dataScope;

    public RolePermissionId() {
    }

    public RolePermissionId(Long roleId, Long permissionId, String dataScope) {
        this.roleId = roleId;
        this.permissionId = permissionId;
        this.dataScope = dataScope;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getPermissionId() {
        return permissionId;
    }

    public void setPermissionId(Long permissionId) {
        this.permissionId = permissionId;
    }

    public String getDataScope() {
        return dataScope;
    }

    public void setDataScope(String dataScope) {
        this.dataScope = dataScope;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RolePermissionId that)) return false;
        return Objects.equals(roleId, that.roleId)
                && Objects.equals(permissionId, that.permissionId)
                && Objects.equals(dataScope, that.dataScope);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roleId, permissionId, dataScope);
    }
}
