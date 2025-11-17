package com.hkd.notify.service;

import cn.hutool.core.util.IdUtil;
import com.hkd.notify.entity.NotificationLog;
import com.hkd.notify.mapper.NotificationLogMapper;
import com.hkd.notify.model.NotificationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Notification Log Service
 *
 * Tracks all sent notifications for:
 * - Audit trail
 * - Debugging
 * - Analytics
 *
 * @author HKD Team
 */
@Service
@Slf4j
public class NotificationLogService {

    @Autowired
    private NotificationLogMapper logMapper;

    /**
     * Create notification log
     *
     * @param message Notification message
     * @param channel Channel type
     * @return Log ID
     */
    public String createLog(NotificationMessage message, String channel) {
        String logId = IdUtil.fastSimpleUUID();

        NotificationLog notificationLog = NotificationLog.builder()
                .logId(logId)
                .userId(message.getUserId())
                .channel(channel)
                .receiver(message.getReceiver())
                .templateId(message.getTemplateId())
                .subject(message.getSubject())
                .content(truncateContent(message.getContent()))
                .status("PENDING")
                .retryCount(message.getRetryCount())
                .build();

        logMapper.insert(notificationLog);

        log.debug("通知日志已创建: logId={}, userId={}, channel={}",
                logId, message.getUserId(), channel);

        return logId;
    }

    /**
     * Update log status
     *
     * @param logId        Log ID
     * @param status       Status (SUCCESS, FAILED)
     * @param errorMessage Error message (if failed)
     */
    public void updateLogStatus(String logId, String status, String errorMessage) {
        NotificationLog notificationLog = NotificationLog.builder()
                .status(status)
                .errorMessage(errorMessage)
                .sentTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();

        logMapper.update(notificationLog, new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<NotificationLog>()
                .eq("log_id", logId));

        log.debug("通知日志状态已更新: logId={}, status={}", logId, status);
    }

    /**
     * Truncate content for storage (max 1000 chars)
     */
    private String truncateContent(String content) {
        if (content == null) {
            return null;
        }

        if (content.length() <= 1000) {
            return content;
        }

        return content.substring(0, 1000) + "...";
    }
}
