package com.algoviz.auth.service;

import com.algoviz.core.config.AppProperties;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenStore {

    private static final String TOKEN_PREFIX = "auth:refresh:";
    private static final String USER_SET_PREFIX = "auth:user-refresh:";

    private final StringRedisTemplate redisTemplate;
    private final Duration refreshTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenStore(StringRedisTemplate redisTemplate, AppProperties properties) {
        this.redisTemplate = redisTemplate;
        long seconds = properties.jwt() != null ? properties.jwt().refreshExpirationSeconds() : 604800L;
        this.refreshTtl = Duration.ofSeconds(seconds);
    }

    public String issueToken(UUID userId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redisTemplate.opsForValue().set(TOKEN_PREFIX + token, userId.toString(), refreshTtl);
        redisTemplate.opsForSet().add(USER_SET_PREFIX + userId, token);
        redisTemplate.expire(USER_SET_PREFIX + userId, refreshTtl);
        return token;
    }

    public Optional<UUID> consumeToken(String token) {
        String key = TOKEN_PREFIX + token;
        String userIdStr = redisTemplate.opsForValue().getAndDelete(key);
        if (userIdStr == null || userIdStr.isBlank()) {
            return Optional.empty();
        }
        UUID userId = UUID.fromString(userIdStr);
        redisTemplate.opsForSet().remove(USER_SET_PREFIX + userId, token);
        return Optional.of(userId);
    }

    public void revokeToken(String token) {
        consumeToken(token);
    }

    public void revokeAllForUser(UUID userId) {
        String setKey = USER_SET_PREFIX + userId;
        Set<String> tokens = redisTemplate.opsForSet().members(setKey);
        if (tokens != null && !tokens.isEmpty()) {
            for (String token : tokens) {
                redisTemplate.delete(TOKEN_PREFIX + token);
            }
        }
        redisTemplate.delete(setKey);
    }
}
