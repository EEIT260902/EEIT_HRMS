package com.eeit.hrms.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "payslip_items")
public class PayslipItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payslip_item_id")
    private Long payslipItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payslip_id", nullable = false)
    private Payslip payslip;

    @Column(name = "component_id")
    private Long componentId;

    @Column(name = "component_code_snapshot", nullable = false, length = 50)
    private String componentCodeSnapshot;

    @Column(name = "component_name_snapshot", nullable = false, length = 100)
    private String componentNameSnapshot;

    @Column(name = "item_type", nullable = false, length = 30)
    private String itemType; // EARNING, DEDUCTION, EMPLOYER_CONTRIBUTION

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "calculation_basis", length = 255)
    private String calculationBasis;

    public void setPayslip(Payslip payslip) { this.payslip = payslip; }

	public Long getPayslipItemId() {
		return payslipItemId;
	}

	public void setPayslipItemId(Long payslipItemId) {
		this.payslipItemId = payslipItemId;
	}

	public Long getComponentId() {
		return componentId;
	}

	public void setComponentId(Long componentId) {
		this.componentId = componentId;
	}

	public String getComponentCodeSnapshot() {
		return componentCodeSnapshot;
	}

	public void setComponentCodeSnapshot(String componentCodeSnapshot) {
		this.componentCodeSnapshot = componentCodeSnapshot;
	}

	public String getComponentNameSnapshot() {
		return componentNameSnapshot;
	}

	public void setComponentNameSnapshot(String componentNameSnapshot) {
		this.componentNameSnapshot = componentNameSnapshot;
	}

	public String getItemType() {
		return itemType;
	}

	public void setItemType(String itemType) {
		this.itemType = itemType;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getCalculationBasis() {
		return calculationBasis;
	}

	public void setCalculationBasis(String calculationBasis) {
		this.calculationBasis = calculationBasis;
	}
    
    // 請用 Eclipse Alt+Shift+S 產生其餘欄位的 Getters and Setters（唯獨不要勾選 payslip 的 Getter）
}
