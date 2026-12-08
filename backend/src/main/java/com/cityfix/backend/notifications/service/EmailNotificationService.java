package com.cityfix.backend.notifications.service;

import com.cityfix.backend.notifications.event.RequestStatusChangedEvent;

public interface EmailNotificationService {

    void sendStatusChangeNotification(RequestStatusChangedEvent event);
}
