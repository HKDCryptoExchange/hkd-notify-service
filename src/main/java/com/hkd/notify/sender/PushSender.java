package com.hkd.notify.sender;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Notification;
import com.hkd.notify.model.NotificationMessage;
import com.hkd.notify.service.NotificationLogService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Push Notification Sender (Firebase FCM / APNs)
 *
 * Consumes from RocketMQ topic: notification.push
 *
 * @author HKD Team
 */
@Service
@Slf4j
@RocketMQMessageListener(
        topic = "notification.push",
        consumerGroup = "push-sender-group"
)
public class PushSender implements RocketMQListener<NotificationMessage> {

    @Autowired
    private NotificationLogService logService;

    @Override
    public void onMessage(NotificationMessage message) {
        String logId = null;

        try {
            log.info("开始发送Push通知: receiver={}, subject={}",
                    message.getReceiver(), message.getSubject());

            // 1. Create log
            logId = logService.createLog(message, "PUSH");

            // 2. Check if Firebase is initialized
            if (FirebaseMessaging.getInstance() == null) {
                log.warn("Firebase 未初始化，跳过实际发送（仅记录日志）");
                logService.updateLogStatus(logId, "SUCCESS", "Mock mode - Firebase not configured");
                return;
            }

            // 3. Build FCM message
            com.google.firebase.messaging.Message fcmMessage = com.google.firebase.messaging.Message.builder()
                    .setToken(message.getReceiver())  // Device FCM token
                    .setNotification(Notification.builder()
                            .setTitle(message.getSubject())
                            .setBody(message.getContent())
                            .build())
                    .build();

            // 4. Send via Firebase
            String response = FirebaseMessaging.getInstance().send(fcmMessage);

            // 5. Handle response
            logService.updateLogStatus(logId, "SUCCESS", null);
            log.info("Push通知发送成功: receiver={}, messageId={}",
                    message.getReceiver(), response);

        } catch (FirebaseMessagingException e) {
            log.error("Push通知发送失败: receiver={}, errorCode={}",
                    message.getReceiver(), e.getErrorCode(), e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }

        } catch (Exception e) {
            log.error("Push通知发送异常: receiver={}", message.getReceiver(), e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }
        }
    }
}
