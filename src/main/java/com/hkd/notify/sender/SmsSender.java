package com.hkd.notify.sender;

import com.hkd.notify.model.NotificationMessage;
import com.hkd.notify.service.NotificationLogService;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * SMS Sender (Twilio)
 *
 * Consumes from RocketMQ topic: notification.sms
 *
 * @author HKD Team
 */
@Service
@Slf4j
@RocketMQMessageListener(
        topic = "notification.sms",
        consumerGroup = "sms-sender-group"
)
public class SmsSender implements RocketMQListener<NotificationMessage> {

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.from-number:+1234567890}")
    private String fromNumber;

    @Autowired
    private NotificationLogService logService;

    @Override
    public void onMessage(NotificationMessage message) {
        String logId = null;

        try {
            log.info("开始发送短信: receiver={}", message.getReceiver());

            // 1. Create log
            logId = logService.createLog(message, "SMS");

            // 2. Check if Twilio is configured
            if (accountSid == null || accountSid.isEmpty() || accountSid.startsWith("your_")) {
                log.warn("Twilio 未配置，跳过实际发送（仅记录日志）");
                logService.updateLogStatus(logId, "SUCCESS", "Mock mode - Twilio not configured");
                return;
            }

            // 3. Initialize Twilio
            Twilio.init(accountSid, authToken);

            // 4. Send SMS
            Message twilioMessage = Message.creator(
                    new PhoneNumber(message.getReceiver()),
                    new PhoneNumber(fromNumber),
                    message.getContent()
            ).create();

            // 5. Handle response
            String status = twilioMessage.getStatus().toString();
            if ("sent".equalsIgnoreCase(status) ||
                "delivered".equalsIgnoreCase(status) ||
                "queued".equalsIgnoreCase(status)) {

                logService.updateLogStatus(logId, "SUCCESS", null);
                log.info("短信发送成功: receiver={}, status={}, sid={}",
                        message.getReceiver(), status, twilioMessage.getSid());

            } else {
                String errorMsg = "Twilio status: " + status;
                logService.updateLogStatus(logId, "FAILED", errorMsg);
                log.error("短信发送失败: receiver={}, status={}",
                        message.getReceiver(), status);
            }

        } catch (Exception e) {
            log.error("短信发送异常: receiver={}", message.getReceiver(), e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }
        }
    }
}
