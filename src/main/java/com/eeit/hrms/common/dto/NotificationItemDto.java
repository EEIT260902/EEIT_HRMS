package com.eeit.hrms.common.dto;

public record NotificationItemDto(
        String id,
        String tag,
        String title,
        String description,
        String link,
        String tone,
        String iconClass
) {
}
