package com.eeit.hrms.payroll.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_insurance_settings")
public class EmployeeInsuranceSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "setting_id")
    private Long settingId;

    @NotNull(message = "員工不可為空")
    @Column(name = "employee_id", nullable = false, unique = true)
    private Long employeeId;

    @NotNull(message = "眷屬口數不可為空")
    @Min(value = 0, message = "眷屬口數不可小於 0 口")
    @Max(value = 3, message = "依健保法規，計費眷屬口數上限為 3 口")
    @Column(name = "dependents_count", nullable = false)
    private Integer dependentsCount = 0;

    @NotNull(message = "勞退自提比例不可為空")
    @DecimalMin(value = "0.00", message = "勞退自提比例不可小於 0%")
    @DecimalMax(value = "6.00", message = "依勞退條例，勞退自提上限為 6%")
    @Column(name = "voluntary_pension_rate", precision = 5, scale = 2, nullable = false)
    private BigDecimal voluntaryPensionRate = BigDecimal.ZERO;

    @Column(name = "insured_salary", precision = 12, scale = 2, nullable = false)
    private BigDecimal insuredSalary = new BigDecimal("50000.00");

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getSettingId() { return settingId; }
    public void setSettingId(Long settingId) { this.settingId = settingId; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public Integer getDependentsCount() { return dependentsCount; }
    public void setDependentsCount(Integer dependentsCount) { this.dependentsCount = dependentsCount; }

    public BigDecimal getVoluntaryPensionRate() { return voluntaryPensionRate; }
    public void setVoluntaryPensionRate(BigDecimal voluntaryPensionRate) { this.voluntaryPensionRate = voluntaryPensionRate; }

    public BigDecimal getInsuredSalary() { return insuredSalary; }
    public void setInsuredSalary(BigDecimal insuredSalary) { this.insuredSalary = insuredSalary; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
