package com.cityfix.backend.notifications.service.impl;

import com.cityfix.backend.notifications.config.NotificationProperties;
import com.cityfix.backend.notifications.event.RequestStatusChangedEvent;
import com.cityfix.backend.notifications.service.EmailNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationServiceImpl implements EmailNotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(EmailNotificationServiceImpl.class);

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    public EmailNotificationServiceImpl(
            JavaMailSender mailSender,
            NotificationProperties properties
    ) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void sendStatusChangeNotification(RequestStatusChangedEvent event) {
        if (!properties.enabled()) {
            return;
        }

        int maxAttempts = Math.max(1, properties.maxAttempts());
        long retryDelayMs = Math.max(0L, properties.retryDelayMs());
        SimpleMailMessage message = buildMessage(event);

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                mailSender.send(message);
                LOG.info("Sent status notification for request #{} (status={}) on attempt {}",
                        event.requestId(), event.newStatus(), attempt);
                return;
            } catch (MailException ex) {
                if (attempt == maxAttempts) {
                    LOG.error("Failed to deliver status notification for request #{} (status={}) after {} attempts: {}",
                            event.requestId(), event.newStatus(), maxAttempts, ex.getMessage());
                    return;
                }
                LOG.warn("Notification attempt {}/{} failed for request #{}: {}",
                        attempt, maxAttempts, event.requestId(), ex.getMessage());
                sleepBeforeRetry(retryDelayMs);
            }
        }
    }

    private SimpleMailMessage buildMessage(RequestStatusChangedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.fromAddress());
        message.setTo(event.citizenEmail());
        message.setSubject("[CityFix] Обращение #" + event.requestId() + " — статус: " + event.newStatus());

        StringBuilder body = new StringBuilder();
        body.append("Здравствуйте, ").append(event.citizenName()).append("!\n\n")
                .append("Статус вашего обращения #").append(event.requestId())
                .append(" («").append(event.requestTitle()).append("») изменён на: ")
                .append(event.newStatus()).append(".\n");

        if (event.resolutionNote() != null && !event.resolutionNote().isBlank()) {
            body.append("\nПояснение: ").append(event.resolutionNote()).append("\n");
        }
        body.append("\nС уважением,\nПортал CityFix");

        message.setText(body.toString());
        return message;
    }

    private void sleepBeforeRetry(long delayMs) {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
