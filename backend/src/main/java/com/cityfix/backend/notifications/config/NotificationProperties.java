package com.cityfix.backend.notifications.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cityfix.notifications")
public record NotificationProperties(
        boolean enabled,
        String fromAddress,
        int maxAttempts,
        long retryDelayMs
) {
}
