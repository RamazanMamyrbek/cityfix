package com.cityfix.backend.notifications.service.impl;

import com.cityfix.backend.notifications.config.NotificationProperties;
import com.cityfix.backend.notifications.event.RequestStatusChangedEvent;
import com.cityfix.backend.requests.entity.RequestStatus;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class EmailNotificationServiceTest {

    @Test
    void retriesBoundedNumberOfTimesAndDoesNotPropagateSmtpFailure() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP unavailable"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        NotificationProperties props = new NotificationProperties(true, "no-reply@cityfix.local", 3, 1L);
        EmailNotificationServiceImpl service = new EmailNotificationServiceImpl(mailSender, props);

        service.sendStatusChangeNotification(new RequestStatusChangedEvent(
                42L, "Не работает фонарь", "citizen@cityfix.local", "Amina", RequestStatus.RESOLVED, "Заменен"));

        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendsEmailOnFirstAttemptWhenSmtpIsAvailable() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        NotificationProperties props = new NotificationProperties(true, "no-reply@cityfix.local", 3, 1L);
        EmailNotificationServiceImpl service = new EmailNotificationServiceImpl(mailSender, props);

        service.sendStatusChangeNotification(new RequestStatusChangedEvent(
                10L, "Яма на дороге", "citizen@cityfix.local", "Amina", RequestStatus.ACCEPTED, null));

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
