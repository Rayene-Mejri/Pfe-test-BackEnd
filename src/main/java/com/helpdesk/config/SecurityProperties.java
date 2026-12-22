package com.helpdesk.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code agentKey} vide : la réception des rapports d'agents est désactivée. */
@ConfigurationProperties("app.security")
public record SecurityProperties(String jwtSecret, Duration jwtTtl, String agentKey) {

    public SecurityProperties {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET is required and must be at least 32 bytes");
        }
        if (agentKey != null && !agentKey.isBlank() && agentKey.length() < 24) {
            throw new IllegalArgumentException("AGENT_KEY must be at least 24 characters");
        }
    }
}
