package com.eeit.hrms.attendance.dto;
import jakarta.validation.constraints.Size;
public class OvertimeDecisionRequest {
    @Size(max=500) private String decisionNote;
    public String getDecisionNote(){return decisionNote;} public void setDecisionNote(String v){decisionNote=v;}
}
