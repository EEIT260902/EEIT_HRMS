package com.eeit.hrms.attendance.entity;

import java.math.BigDecimal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "attendance_summary_items", schema = "dbo")
public class AttendanceSummaryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "summary_item_id")
    private Long summaryItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "summary_id", nullable = false)
    private AttendanceSummary summary;

    @Column(name = "item_code", nullable = false, length = 50)
    private String itemCode;

    @Column(name = "minutes", nullable = false)
    private Integer minutes;

    @Column(name = "paid_ratio_snapshot", precision = 9, scale = 6)
    private BigDecimal paidRatioSnapshot;

    public Long getSummaryItemId() { return summaryItemId; }
    public void setSummaryItemId(Long summaryItemId) { this.summaryItemId = summaryItemId; }
    public AttendanceSummary getSummary() { return summary; }
    public void setSummary(AttendanceSummary summary) { this.summary = summary; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public Integer getMinutes() { return minutes; }
    public void setMinutes(Integer minutes) { this.minutes = minutes; }
    public BigDecimal getPaidRatioSnapshot() { return paidRatioSnapshot; }
    public void setPaidRatioSnapshot(BigDecimal paidRatioSnapshot) { this.paidRatioSnapshot = paidRatioSnapshot; }
}
