package com.eeit.hrms.attendance.entity;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import com.eeit.hrms.employee.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "leave_balances", schema = "dbo")
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "leave_balance_id")
    private Long leaveBalanceId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leave_type_id", nullable = false)
    private LeaveType leaveType;

    @Column(name = "balance_year", nullable = false)
    private Short balanceYear;

    @Column(name = "allocated_minutes", nullable = false)
    private Integer allocatedMinutes;

    @Column(name = "used_minutes", nullable = false)
    private Integer usedMinutes = 0;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (this.updatedAt == null) this.updatedAt = LocalDateTime.now(ZoneOffset.UTC);
        if (this.usedMinutes == null) this.usedMinutes = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getLeaveBalanceId() { return leaveBalanceId; }
    public void setLeaveBalanceId(Long leaveBalanceId) { this.leaveBalanceId = leaveBalanceId; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public LeaveType getLeaveType() { return leaveType; }
    public void setLeaveType(LeaveType leaveType) { this.leaveType = leaveType; }
    public Short getBalanceYear() { return balanceYear; }
    public void setBalanceYear(Short balanceYear) { this.balanceYear = balanceYear; }
    public Integer getAllocatedMinutes() { return allocatedMinutes; }
    public void setAllocatedMinutes(Integer allocatedMinutes) { this.allocatedMinutes = allocatedMinutes; }
    public Integer getUsedMinutes() { return usedMinutes; }
    public void setUsedMinutes(Integer usedMinutes) { this.usedMinutes = usedMinutes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
