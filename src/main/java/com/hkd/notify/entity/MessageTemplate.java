package com.hkd.notify.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Message Template Entity
 *
 * @author HKD Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("message_templates")
public class MessageTemplate {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * Template ID (e.g., "WELCOME_EMAIL", "LOGIN_OTP")
     */
    private String templateId;

    /**
     * Template name
     */
    private String templateName;

    /**
     * Language code (zh-CN, en-US)
     */
    private String language;

    /**
     * Channel
     */
    private String channel;

    /**
     * Subject (for email)
     */
    private String subject;

    /**
     * Content template (supports ${variable} placeholders)
     */
    private String content;

    /**
     * Template description
     */
    private String description;

    /**
     * Status (ACTIVE, INACTIVE)
     */
    @Builder.Default
    private String status = "ACTIVE";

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
