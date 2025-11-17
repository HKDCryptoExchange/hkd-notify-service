package com.hkd.notify.sender;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hkd.notify.model.NotificationMessage;
import com.hkd.notify.service.NotificationLogService;
import com.hkd.notify.websocket.NotificationWebSocketHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * WebSocket Sender
 *
 * Consumes from RocketMQ topic: notification.websocket
 * Pushes real-time notifications via WebSocket
 *
 * @author HKD Team
 */
@Service
@Slf4j
@RocketMQMessageListener(
        topic = "notification.websocket",
        consumerGroup = "websocket-sender-group"
)
public class WebSocketSender implements RocketMQListener<NotificationMessage> {

    @Autowired
    private NotificationWebSocketHandler webSocketHandler;

    @Autowired
    private NotificationLogService logService;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public void onMessage(NotificationMessage message) {
        String logId = null;

        try {
            log.info("开始推送WebSocket通知: userId={}, subject={}",
                    message.getUserId(), message.getSubject());

            // 1. Create log
            logId = logService.createLog(message, "WEBSOCKET");

            // 2. Build WebSocket message (JSON format)
            Map<String, Object> wsMessage = new HashMap<>();
            wsMessage.put("type", "notification");
            wsMessage.put("messageId", message.getMessageId());
            wsMessage.put("subject", message.getSubject());
            wsMessage.put("content", message.getContent());
            wsMessage.put("timestamp", System.currentTimeMillis());

            String jsonMessage = objectMapper.writeValueAsString(wsMessage);

            // 3. Push via WebSocket
            webSocketHandler.pushToUser(message.getUserId(), jsonMessage);

            // 4. Update log
            logService.updateLogStatus(logId, "SUCCESS", null);
            log.info("WebSocket通知推送完成: userId={}", message.getUserId());

        } catch (Exception e) {
            log.error("WebSocket通知推送异常: userId={}", message.getUserId(), e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }
        }
    }
}
