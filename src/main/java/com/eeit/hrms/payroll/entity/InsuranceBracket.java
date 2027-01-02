package com.eeit.hrms.payroll.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "insurance_brackets")
public class InsuranceBracket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bracket_id")
    private Long bracketId;

    @NotBlank(message = "保險別不可為空")
    @Column(name = "insurance_type", nullable = false, length = 20)
    private String insuranceType;

    @NotNull(message = "起薪不可為空")
    @DecimalMin(value = "0.00", message = "起薪不可為負數")
    @Column(name = "wage_from", precision = 12, scale = 2, nullable = false)
    private BigDecimal wageFrom;

    @NotNull(message = "訖薪不可為空")
    @DecimalMin(value = "0.00", message = "訖薪不可為負數")
    @Column(name = "wage_to", precision = 12, scale = 2, nullable = false)
    private BigDecimal wageTo;

    @NotNull(message = "投保額不可為空")
    @DecimalMin(value = "0.00", message = "投保額不可為負數")
    @Column(name = "insured_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal insuredAmount;

    @NotNull(message = "生效日不可為空")
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

	public Long getBracketId() {
		return bracketId;
	}

	public void setBracketId(Long bracketId) {
		this.bracketId = bracketId;
	}

	public String getInsuranceType() {
		return insuranceType;
	}

	public void setInsuranceType(String insuranceType) {
		this.insuranceType = insuranceType;
	}

	public BigDecimal getWageFrom() {
		return wageFrom;
	}

	public void setWageFrom(BigDecimal wageFrom) {
		this.wageFrom = wageFrom;
	}

	public BigDecimal getWageTo() {
		return wageTo;
	}

	public void setWageTo(BigDecimal wageTo) {
		this.wageTo = wageTo;
	}

	public BigDecimal getInsuredAmount() {
		return insuredAmount;
	}

	public void setInsuredAmount(BigDecimal insuredAmount) {
		this.insuredAmount = insuredAmount;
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
