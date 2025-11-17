package com.hkd.notify.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Notification Request
 *
 * @author HKD Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    /**
     * User ID
     */
    @NotBlank(message = "userId cannot be empty")
    private String userId;

    /**
     * Notification channel: EMAIL, SMS, PUSH, WEBSOCKET, INAPP
     */
    @NotNull(message = "channel cannot be null")
    private NotificationChannel channel;

    /**
     * Receiver (email, phone number, device token)
     */
    @NotBlank(message = "receiver cannot be empty")
    private String receiver;

    /**
     * Template ID
     */
    @NotBlank(message = "templateId cannot be empty")
    private String templateId;

    /**
     * Language code (zh-CN, en-US, etc.)
     */
    @Builder.Default
    private String language = "zh-CN";

    /**
     * Template parameters
     */
    private Map<String, Object> params;

    /**
     * Priority: HIGH, MEDIUM, LOW
     */
    @Builder.Default
    private NotificationPriority priority = NotificationPriority.MEDIUM;

    /**
     * Whether to send immediately (bypass rate limiting for important notifications)
     */
    @Builder.Default
    private Boolean immediate = false;
}
