package com.hkd.notify.service;

import com.hkd.notify.model.NotificationChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Rate Limiter Service
 *
 * Prevents users from receiving too many notifications
 * using Token Bucket algorithm with Redis + Lua script
 *
 * @author HKD Team
 */
@Service
@Slf4j
public class RateLimiterService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    // Lua script for token bucket rate limiting
    private static final String RATE_LIMIT_LUA = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])

            local bucket = redis.call('HMGET', key, 'tokens', 'last_time')
            local tokens = tonumber(bucket[1]) or capacity
            local last_time = tonumber(bucket[2]) or now

            local delta = math.max(0, now - last_time)
            local filled_tokens = math.min(capacity, tokens + delta * rate)

            if filled_tokens >= 1 then
                redis.call('HMSET', key, 'tokens', filled_tokens - 1, 'last_time', now)
                redis.call('EXPIRE', key, 3600)
                return 1
            else
                redis.call('HMSET', key, 'tokens', filled_tokens, 'last_time', now)
                redis.call('EXPIRE', key, 3600)
                return 0
            end
            """;

    /**
     * Check if notification is allowed
     *
     * @param userId  User ID
     * @param channel Notification channel
     * @return true if allowed, false if rate limited
     */
    public boolean allow(String userId, NotificationChannel channel) {
        String key = buildRateLimitKey(userId, channel);

        // Get rate limit config for channel
        int capacity = getCapacity(channel);
        double rate = getRate(channel);
        long now = System.currentTimeMillis() / 1000;  // Convert to seconds

        // Execute Lua script
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(RATE_LIMIT_LUA, Long.class);
        List<String> keys = Collections.singletonList(key);

        Long result = redisTemplate.execute(
                script,
                keys,
                String.valueOf(capacity),
                String.valueOf(rate),
                String.valueOf(now)
        );

        boolean allowed = result != null && result == 1;

        if (!allowed) {
            log.warn("通知被限流: userId={}, channel={}", userId, channel);
        }

        return allowed;
    }

    /**
     * Build rate limit key
     */
    private String buildRateLimitKey(String userId, NotificationChannel channel) {
        return String.format("notify:rate:%s:%s", userId, channel.name());
    }

    /**
     * Get token bucket capacity by channel
     */
    private int getCapacity(NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> 10;       // 10 emails max
            case SMS -> 5;          // 5 SMS max
            case PUSH -> 20;        // 20 push notifications max
            case WEBSOCKET -> 100;  // 100 WebSocket messages max
            case INAPP -> 50;       // 50 in-app messages max
        };
    }

    /**
     * Get token refill rate (tokens per second) by channel
     */
    private double getRate(NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> 0.0028;    // ~10 per hour
            case SMS -> 0.0014;      // ~5 per hour
            case PUSH -> 0.0056;     // ~20 per hour
            case WEBSOCKET -> 0.1;   // ~360 per hour
            case INAPP -> 0.0139;    // ~50 per hour
        };
    }
}
