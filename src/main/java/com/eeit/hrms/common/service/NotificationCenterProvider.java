package com.eeit.hrms.common.service;

import com.eeit.hrms.common.dto.NotificationItemDto;
import com.eeit.hrms.common.security.CurrentUserPrincipal;

import java.util.List;

public interface NotificationCenterProvider {

    List<NotificationItemDto> provideNotifications(CurrentUserPrincipal principal);
}
