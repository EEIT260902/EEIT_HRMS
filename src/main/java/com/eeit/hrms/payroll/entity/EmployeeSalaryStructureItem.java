package com.eeit.hrms.payroll.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "employee_salary_structure_items")
public class EmployeeSalaryStructureItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "salary_structure_item_id")
    private Long salaryStructureItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_structure_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private EmployeeSalaryStructure salaryStructure;


    @Column(name = "component_id", nullable = false)
    private Long componentId;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "remark", length = 255)
    private String remark;

	public Long getSalaryStructureItemId() {
		return salaryStructureItemId;
	}

	public void setSalaryStructureItemId(Long salaryStructureItemId) {
		this.salaryStructureItemId = salaryStructureItemId;
	}

	public EmployeeSalaryStructure getSalaryStructure() {
		return salaryStructure;
	}

	public void setSalaryStructure(EmployeeSalaryStructure salaryStructure) {
		this.salaryStructure = salaryStructure;
	}

	public Long getComponentId() {
		return componentId;
	}

	public void setComponentId(Long componentId) {
		this.componentId = componentId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getRemark() {
		return remark;
	}

	public void setRemark(String remark) {
		this.remark = remark;
	}

}
