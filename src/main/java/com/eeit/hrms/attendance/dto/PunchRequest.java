package com.eeit.hrms.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PunchRequest {

    @NotBlank(message = "打卡類型不可為空")
    @Pattern(regexp = "^(IN|OUT)$", message = "打卡類型必須為 IN 或 OUT")
    private String punchType;

    @Size(max = 20, message = "打卡方式長度不可超過 20 字元")
    private String punchMethod = "WEB";

    @Size(max = 200, message = "打卡地點長度不可超過 200 字元")
    private String punchLocation;

    @Size(max = 500, message = "備註長度不可超過 500 字元")
    private String remark;

    public String getPunchType() { return punchType; }
    public void setPunchType(String punchType) { this.punchType = punchType; }
    public String getPunchMethod() { return punchMethod; }
    public void setPunchMethod(String punchMethod) { this.punchMethod = punchMethod; }
    public String getPunchLocation() { return punchLocation; }
    public void setPunchLocation(String punchLocation) { this.punchLocation = punchLocation; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
