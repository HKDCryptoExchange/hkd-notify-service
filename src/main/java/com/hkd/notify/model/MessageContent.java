package com.hkd.notify.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Rendered Message Content
 *
 * @author HKD Team
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageContent {

    /**
     * Subject (for email)
     */
    private String subject;

    /**
     * Message content
     */
    private String content;
}
