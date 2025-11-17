package com.hkd.notify.service;

import cn.hutool.core.util.IdUtil;
import com.hkd.notify.model.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Notification Service - Core service for sending notifications
 *
 * Architecture:
 * 1. Validate request
 * 2. Check deduplication
 * 3. Check rate limiting
 * 4. Render template
 * 5. Send to RocketMQ
 *
 * @author HKD Team
 */
@Service
@Slf4j
public class NotificationService {

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    @Autowired
    private MessageTemplateService templateService;

    @Autowired
    private NotificationLogService logService;

    @Autowired
    private DuplicateChecker duplicateChecker;

    @Autowired
    private RateLimiterService rateLimiterService;

    /**
     * Send notification
     */
    public void sendNotification(NotificationRequest request) {
        try {
            log.info("收到通知请求: userId={}, channel={}, template={}",
                    request.getUserId(), request.getChannel(), request.getTemplateId());

            // 1. 参数验证（Spring Validation已经完成）

            // 2. 去重检查（防止重复发送）
            if (!request.getImmediate() && duplicateChecker.isDuplicate(request)) {
                log.warn("重复通知，跳过: userId={}, template={}",
                        request.getUserId(), request.getTemplateId());
                return;
            }

            // 3. 限流检查（防止频繁发送）
            if (!request.getImmediate() &&
                !rateLimiterService.allow(request.getUserId(), request.getChannel())) {
                log.warn("触发限流，跳过: userId={}, channel={}",
                        request.getUserId(), request.getChannel());
                return;
            }

            // 4. 渲染模板
            MessageContent content = templateService.render(
                    request.getTemplateId(),
                    request.getLanguage(),
                    request.getParams()
            );

            // 5. 构建消息
            NotificationMessage message = NotificationMessage.builder()
                    .messageId(IdUtil.fastSimpleUUID())
                    .userId(request.getUserId())
                    .channel(request.getChannel())
                    .receiver(request.getReceiver())
                    .subject(content.getSubject())
                    .content(content.getContent())
                    .templateId(request.getTemplateId())
                    .priority(request.getPriority())
                    .retryCount(0)
                    .build();

            // 6. 发送到消息队列（同步处理）
            String topic = getTopic(request.getChannel());
            rocketMQTemplate.syncSend(topic, message);

            log.info("通知消息已发送到MQ: userId={}, channel={}, messageId={}",
                    request.getUserId(), request.getChannel(), message.getMessageId());

        } catch (Exception e) {
            log.error("发送通知失败: userId={}, channel={}",
                    request.getUserId(), request.getChannel(), e);
            throw new RuntimeException("发送通知失败: " + e.getMessage());
        }
    }

    /**
     * Get RocketMQ topic by channel
     */
    private String getTopic(NotificationChannel channel) {
        return "notification." + channel.name().toLowerCase();
    }
}
