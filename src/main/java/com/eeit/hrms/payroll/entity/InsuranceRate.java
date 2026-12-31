package com.eeit.hrms.payroll.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "insurance_rates")
public class InsuranceRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "insurance_rate_id")
    private Long insuranceRateId;

    @NotBlank(message = "保險別不可為空")
    @Column(name = "insurance_type", nullable = false, length = 20)
    private String insuranceType;

    @NotNull(message = "總費率不可為空")
    @Column(name = "rate", precision = 8, scale = 4, nullable = false)
    private BigDecimal rate;

    @NotNull(message = "員工負擔比例不可為空")
    @Column(name = "employee_ratio", precision = 5, scale = 4, nullable = false)
    private BigDecimal employeeRatio;

    @NotNull(message = "雇主負擔比例不可為空")
    @Column(name = "employer_ratio", precision = 5, scale = 4, nullable = false)
    private BigDecimal employerRatio;

    @NotNull(message = "政府負擔比例不可為空")
    @Column(name = "government_ratio", precision = 5, scale = 4, nullable = false)
    private BigDecimal governmentRatio;

    @NotNull(message = "生效日不可為空")
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

	public Long getInsuranceRateId() {
		return insuranceRateId;
	}

	public void setInsuranceRateId(Long insuranceRateId) {
		this.insuranceRateId = insuranceRateId;
	}

	public String getInsuranceType() {
		return insuranceType;
	}

	public void setInsuranceType(String insuranceType) {
		this.insuranceType = insuranceType;
	}

	public BigDecimal getRate() {
		return rate;
	}

	public void setRate(BigDecimal rate) {
		this.rate = rate;
	}

	public BigDecimal getEmployeeRatio() {
		return employeeRatio;
	}

	public void setEmployeeRatio(BigDecimal employeeRatio) {
		this.employeeRatio = employeeRatio;
	}

	public BigDecimal getEmployerRatio() {
		return employerRatio;
	}

	public void setEmployerRatio(BigDecimal employerRatio) {
		this.employerRatio = employerRatio;
	}

	public BigDecimal getGovernmentRatio() {
		return governmentRatio;
	}

	public void setGovernmentRatio(BigDecimal governmentRatio) {
		this.governmentRatio = governmentRatio;
	}

	public LocalDate getEffectiveFrom() {
		return effectiveFrom;
	}

	public void setEffectiveFrom(LocalDate effectiveFrom) {
		this.effectiveFrom = effectiveFrom;
	}

	public LocalDate getEffectiveTo() {
		return effectiveTo;
	}

	public void setEffectiveTo(LocalDate effectiveTo) {
		this.effectiveTo = effectiveTo;
	}

    // 請用 Eclipse Alt+Shift+S 自動產生所有 Getters and Setters
}
