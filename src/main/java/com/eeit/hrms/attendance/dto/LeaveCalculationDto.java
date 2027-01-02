package com.eeit.hrms.attendance.dto;

public class LeaveCalculationDto {
    private Integer calculatedMinutes;
    private String calculatedHoursDisplay;
    private String detailNote;

    public LeaveCalculationDto() {}

    public LeaveCalculationDto(Integer calculatedMinutes, String calculatedHoursDisplay, String detailNote) {
        this.calculatedMinutes = calculatedMinutes;
        this.calculatedHoursDisplay = calculatedHoursDisplay;
        this.detailNote = detailNote;
    }

    public Integer getCalculatedMinutes() { return calculatedMinutes; }
    public void setCalculatedMinutes(Integer calculatedMinutes) { this.calculatedMinutes = calculatedMinutes; }
    public String getCalculatedHoursDisplay() { return calculatedHoursDisplay; }
    public void setCalculatedHoursDisplay(String calculatedHoursDisplay) { this.calculatedHoursDisplay = calculatedHoursDisplay; }
    public String getDetailNote() { return detailNote; }
    public void setDetailNote(String detailNote) { this.detailNote = detailNote; }
}
