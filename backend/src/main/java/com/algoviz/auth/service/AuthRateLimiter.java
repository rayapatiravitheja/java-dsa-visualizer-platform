package com.algoviz.auth.service;

import com.algoviz.core.exception.ApiException;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuthRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private final StringRedisTemplate redisTemplate;

    public AuthRateLimiter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void checkLimit(String action, String clientIp, int maxAttempts) {
        String key = "rl:auth:" + action + ":" + (clientIp == null ? "unknown" : clientIp);
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, WINDOW);
        }
        if (count != null && count > maxAttempts) {
            throw ApiException.rateLimited(
                    "AUTH_RATE_LIMITED", "Too many authentication attempts. Please try again later.");
        }
    }
}
