package com.cityfix.backend.notifications.listener;

import com.cityfix.backend.notifications.event.RequestStatusChangedEvent;
import com.cityfix.backend.notifications.service.EmailNotificationService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RequestNotificationListener {

    private final EmailNotificationService emailNotificationService;

    public RequestNotificationListener(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(RequestStatusChangedEvent event) {
        emailNotificationService.sendStatusChangeNotification(event);
    }
}
