package com.eeit.hrms.attendance.dto;

import jakarta.validation.constraints.Size;

public class ApprovalDecisionRequest {

    @Size(max = 500, message = "審核備註不可超過 500 字")
    private String decisionNote;

    public String getDecisionNote() { return decisionNote; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
}
