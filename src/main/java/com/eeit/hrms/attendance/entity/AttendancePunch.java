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
import jakarta.persistence.Table;

@Entity
@Table(name = "attendance_punches", schema = "dbo")
public class AttendancePunch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "punch_id")
    private Long punchId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "punch_type", nullable = false, length = 20)
    private String punchType;

    @Column(name = "punched_at", nullable = false)
    private LocalDateTime punchedAt;

    @Column(name = "punch_method", nullable = false, length = 20)
    private String punchMethod;

    @Column(name = "punch_location", length = 200)
    private String punchLocation;

    @Column(name = "source_event_key", length = 100)
    private String sourceEventKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attendance_id")
    private AttendanceRecord attendanceRecord;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getPunchId() { return punchId; }
    public void setPunchId(Long punchId) { this.punchId = punchId; }
    public Employee getEmployee() { return employee; }
    public void setEmployee(Employee employee) { this.employee = employee; }
    public String getPunchType() { return punchType; }
    public void setPunchType(String punchType) { this.punchType = punchType; }
    public LocalDateTime getPunchedAt() { return punchedAt; }
    public void setPunchedAt(LocalDateTime punchedAt) { this.punchedAt = punchedAt; }
    public String getPunchMethod() { return punchMethod; }
    public void setPunchMethod(String punchMethod) { this.punchMethod = punchMethod; }
    public String getPunchLocation() { return punchLocation; }
    public void setPunchLocation(String punchLocation) { this.punchLocation = punchLocation; }
    public String getSourceEventKey() { return sourceEventKey; }
    public void setSourceEventKey(String sourceEventKey) { this.sourceEventKey = sourceEventKey; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public AttendanceRecord getAttendanceRecord() { return attendanceRecord; }
    public void setAttendanceRecord(AttendanceRecord attendanceRecord) { this.attendanceRecord = attendanceRecord; }
}
