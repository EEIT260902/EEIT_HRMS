package com.eeit.hrms.common.dto;

public record LeaveBalanceItemDto(
        String leaveCode,
        String leaveName,
        String remainingDaysText,
        String remainingHoursText,
        String subtitle,
        String accentClass,
        String badgeClass,
        String iconClass,
        int remainingPercent,
        String ringColor,
        String paidTag
) {
    public LeaveBalanceItemDto(String leaveCode,
                               String leaveName,
                               String remainingDaysText,
                               String remainingHoursText,
                               String subtitle,
                               String accentClass,
                               String badgeClass,
                               String iconClass) {
        this(leaveCode, leaveName, remainingDaysText, remainingHoursText, subtitle,
                accentClass, badgeClass, iconClass, 100, "#4c7455", "法定假別");
    }
}
