package com.eeit.hrms.attendance.entity;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "work_calendars", schema = "dbo")
public class WorkCalendar {

    @Id
    @Column(name = "work_date")
    private LocalDate workDate;

    @Column(name = "is_workday", nullable = false)
    private Boolean isWorkday;

    @Column(name = "description", length = 200)
    private String description;

    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public Boolean getIsWorkday() { return isWorkday; }
    public void setIsWorkday(Boolean isWorkday) { this.isWorkday = isWorkday; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
