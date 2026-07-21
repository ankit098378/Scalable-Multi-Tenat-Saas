package com.saas.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    private String secret = "dev-secret-key-please-change-me-to-at-least-32-chars-long";
    private long expirationMinutes = 60;
}
