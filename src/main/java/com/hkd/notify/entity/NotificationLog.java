package com.hkd.notify.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Notification Log Entity (for tracking)
 *
 * @author HKD Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("notification_logs")
public class NotificationLog {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * Log ID (UUID)
     */
    private String logId;

    /**
     * User ID
     */
    private String userId;

    /**
     * Channel
     */
    private String channel;

    /**
     * Receiver
     */
    private String receiver;

    /**
     * Template ID
     */
    private String templateId;

    /**
     * Subject
     */
    private String subject;

    /**
     * Content (truncated for storage)
     */
    @TableField(value = "content", typeHandler = org.apache.ibatis.type.BlobTypeHandler.class)
    private String content;

    /**
     * Status: PENDING, SUCCESS, FAILED
     */
    @Builder.Default
    private String status = "PENDING";

    /**
     * Error message (if failed)
     */
    private String errorMessage;

    /**
     * Retry count
     */
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * Sent time
     */
    private LocalDateTime sentTime;

    /**
     * Creation time
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * Update time
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
