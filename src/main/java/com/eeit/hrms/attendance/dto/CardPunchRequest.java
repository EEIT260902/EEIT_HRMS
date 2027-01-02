package com.eeit.hrms.attendance.dto;

import java.time.OffsetDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Payload sent by an authenticated physical card reader. */
public class CardPunchRequest {
    @NotBlank(message = "門禁卡號不可為空")
    @Size(max = 50, message = "門禁卡號不可超過 50 字元")
    private String cardUid;

    @NotBlank(message = "打卡類型不可為空")
    @Pattern(regexp = "^(IN|OUT)$", message = "打卡類型必須為 IN 或 OUT")
    private String punchType;

    @NotBlank(message = "來源事件識別碼不可為空")
    @Size(max = 100, message = "來源事件識別碼不可超過 100 字元")
    private String sourceEventKey;

    @NotNull(message = "刷卡時間不可為空，請提供含時區的 ISO-8601 時間")
    private OffsetDateTime punchedAt;

    @Size(max = 200, message = "刷卡地點不可超過 200 字元")
    private String punchLocation;

    public String getCardUid() { return cardUid; }
    public void setCardUid(String cardUid) { this.cardUid = cardUid; }
    public String getPunchType() { return punchType; }
    public void setPunchType(String punchType) { this.punchType = punchType; }
    public String getSourceEventKey() { return sourceEventKey; }
    public void setSourceEventKey(String sourceEventKey) { this.sourceEventKey = sourceEventKey; }
    public OffsetDateTime getPunchedAt() { return punchedAt; }
    public void setPunchedAt(OffsetDateTime punchedAt) { this.punchedAt = punchedAt; }
    public String getPunchLocation() { return punchLocation; }
    public void setPunchLocation(String punchLocation) { this.punchLocation = punchLocation; }
}
