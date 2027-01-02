package com.eeit.hrms.payroll.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "salary_components")
public class SalaryComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "component_id")
    private Long componentId;

    @NotBlank(message = "項目代碼不可為空")
    @Column(name = "component_code", unique = true, nullable = false, length = 50)
    private String componentCode;

    @NotBlank(message = "項目名稱不可為空")
    @Column(name = "component_name", nullable = false, length = 100)
    private String componentName;

    @NotBlank(message = "類別不可為空")
    @Column(name = "component_type", nullable = false, length = 30)
    private String componentType; // EARNING(收入), DEDUCTION(扣款), EMPLOYER_CONTRIBUTION(雇主負擔)

    @Column(name = "is_taxable", nullable = false)
    private Boolean isTaxable = true; // 應免稅標記

    @NotNull(message = "預設金額不可為空")
    @DecimalMin(value = "0.00", inclusive = true, message = "金額不可為負數") // 驗收測試：攔截負數金額
    @Column(name = "default_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal defaultAmount;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true; // 狀態：啟用(true) / 停用(false)

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // ==========================================
    // Getters and Setters
    // ==========================================

    public Long getComponentId() {
        return componentId;
    }

    public void setComponentId(Long componentId) {
        this.componentId = componentId;
    }

    public String getComponentCode() {
        return componentCode;
    }

    public void setComponentCode(String componentCode) {
        this.componentCode = componentCode;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName;
    }

    public String getComponentType() {
        return componentType;
    }

    public void setComponentType(String componentType) {
        this.componentType = componentType;
    }

    public Boolean getIsTaxable() {
        return isTaxable;
    }

    public void setIsTaxable(Boolean isTaxable) {
        this.isTaxable = isTaxable;
    }

    public BigDecimal getDefaultAmount() {
        return defaultAmount;
    }

    public void setDefaultAmount(BigDecimal defaultAmount) {
        this.defaultAmount = defaultAmount;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
