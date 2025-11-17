package com.hkd.notify.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Notification Message (sent to RocketMQ)
 *
 * @author HKD Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationMessage implements Serializable {

    /**
     * Message ID
     */
    private String messageId;

    /**
     * User ID
     */
    private String userId;

    /**
     * Channel
     */
    private NotificationChannel channel;

    /**
     * Receiver (email address, phone number, device token)
     */
    private String receiver;

    /**
     * Subject (for email)
     */
    private String subject;

    /**
     * Message content
     */
    private String content;

    /**
     * Template ID
     */
    private String templateId;

    /**
     * Priority
     */
    @Builder.Default
    private NotificationPriority priority = NotificationPriority.MEDIUM;

    /**
     * Retry count
     */
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * Creation time
     */
    @Builder.Default
    private LocalDateTime createTime = LocalDateTime.now();
}
