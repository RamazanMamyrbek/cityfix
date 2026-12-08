package com.cityfix.backend.auth.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cityfix.security.cors")
public record CorsProperties(
        List<String> allowedOrigins
) {
}
