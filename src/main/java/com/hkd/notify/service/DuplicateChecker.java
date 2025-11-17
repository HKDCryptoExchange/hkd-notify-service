package com.hkd.notify.service;

import cn.hutool.crypto.digest.MD5;
import com.hkd.notify.model.NotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Duplicate Notification Checker
 *
 * Prevents sending duplicate notifications within a time window
 * using Redis for deduplication
 *
 * @author HKD Team
 */
@Component
@Slf4j
public class DuplicateChecker {

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * Check if notification is duplicate
     *
     * @param request Notification request
     * @return true if duplicate, false otherwise
     */
    public boolean isDuplicate(NotificationRequest request) {
        // Build deduplication key
        String key = buildDuplicateKey(request);

        // Try to set key with expiration (if not exists)
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", getDuplicateWindow(request.getChannel()), TimeUnit.MINUTES);

        // If setIfAbsent returns false, it means key already exists (duplicate)
        return success == null || !success;
    }

    /**
     * Build deduplication key
     *
     * Key format: notify:dup:{userId}:{channel}:{contentHash}
     *
     * Content hash includes: templateId + params (to detect same notification)
     */
    private String buildDuplicateKey(NotificationRequest request) {
        // Generate content hash from templateId and params
        String contentHash = generateContentHash(request);

        return String.format("notify:dup:%s:%s:%s",
                request.getUserId(),
                request.getChannel().name(),
                contentHash);
    }

    /**
     * Generate content hash from template and params
     */
    private String generateContentHash(NotificationRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append(request.getTemplateId());

        if (request.getParams() != null && !request.getParams().isEmpty()) {
            // Sort params to ensure consistent hash
            request.getParams().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> sb.append(":").append(entry.getKey())
                            .append("=").append(entry.getValue()));
        }

        return MD5.create().digestHex(sb.toString());
    }

    /**
     * Get duplicate detection window (in minutes) based on channel
     */
    private long getDuplicateWindow(com.hkd.notify.model.NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> 60;      // 1 hour for email
            case SMS -> 10;        // 10 minutes for SMS
            case PUSH -> 5;        // 5 minutes for push
            case WEBSOCKET -> 1;   // 1 minute for WebSocket
            case INAPP -> 5;       // 5 minutes for in-app
        };
    }
}
