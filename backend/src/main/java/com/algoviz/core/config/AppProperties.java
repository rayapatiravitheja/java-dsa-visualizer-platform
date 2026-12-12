package com.algoviz.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "algoviz")
public record AppProperties(Jwt jwt, Admin admin, Ai ai, Security security) {

    public record Jwt(String secret, long accessExpirationSeconds, long refreshExpirationSeconds) {}

    public record Admin(Bootstrap bootstrap) {
        public record Bootstrap(String email, String username, String password) {}
    }

    public record Ai(
            boolean enabled,
            String apiKey,
            int dailyUserLimit,
            int dailyGlobalLimit,
            String model,
            String baseUrl) {}

    public record Security(String corsAllowedOrigins) {}
}
