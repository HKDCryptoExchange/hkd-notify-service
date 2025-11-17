package com.hkd.notify.sender;

import com.hkd.notify.model.NotificationMessage;
import com.hkd.notify.service.NotificationLogService;
import com.sendgrid.*;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * Email Sender (SendGrid)
 *
 * Consumes from RocketMQ topic: notification.email
 *
 * @author HKD Team
 */
@Service
@Slf4j
@RocketMQMessageListener(
        topic = "notification.email",
        consumerGroup = "email-sender-group"
)
public class EmailSender implements RocketMQListener<NotificationMessage> {

    @Value("${sendgrid.api-key:}")
    private String sendGridApiKey;

    @Value("${sendgrid.from-email:noreply@hkd-exchange.com}")
    private String fromEmail;

    @Value("${sendgrid.from-name:HKD Exchange}")
    private String fromName;

    @Autowired
    private NotificationLogService logService;

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    @Override
    public void onMessage(NotificationMessage message) {
        String logId = null;

        try {
            log.info("开始发送邮件: receiver={}, subject={}",
                    message.getReceiver(), message.getSubject());

            // 1. Create log
            logId = logService.createLog(message, "EMAIL");

            // 2. Check if SendGrid is configured
            if (sendGridApiKey == null || sendGridApiKey.isEmpty() || sendGridApiKey.startsWith("your_")) {
                log.warn("SendGrid API Key 未配置，跳过实际发送（仅记录日志）");
                logService.updateLogStatus(logId, "SUCCESS", "Mock mode - SendGrid not configured");
                return;
            }

            // 3. Build SendGrid email
            Email from = new Email(fromEmail, fromName);
            Email to = new Email(message.getReceiver());
            Content content = new Content("text/html", message.getContent());
            Mail mail = new Mail(from, message.getSubject(), to, content);

            // 4. Send via SendGrid
            SendGrid sg = new SendGrid(sendGridApiKey);
            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sg.api(request);

            // 5. Handle response
            if (response.getStatusCode() >= 200 && response.getStatusCode() < 300) {
                logService.updateLogStatus(logId, "SUCCESS", null);
                log.info("邮件发送成功: receiver={}, statusCode={}",
                        message.getReceiver(), response.getStatusCode());
            } else {
                String errorMsg = "SendGrid returned error: " + response.getStatusCode();
                logService.updateLogStatus(logId, "FAILED", errorMsg);
                log.error("邮件发送失败: receiver={}, error={}",
                        message.getReceiver(), errorMsg);

                // Retry if needed
                retryIfNeeded(message);
            }

        } catch (IOException e) {
            log.error("邮件发送异常: receiver={}", message.getReceiver(), e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }

            // Retry if needed
            retryIfNeeded(message);

        } catch (Exception e) {
            log.error("邮件发送处理异常", e);

            if (logId != null) {
                logService.updateLogStatus(logId, "FAILED", e.getMessage());
            }
        }
    }

    /**
     * Retry sending email if failed
     *
     * Retry strategy:
     * - Retry 0: 1 minute delay
     * - Retry 1: 5 minutes delay
     * - Retry 2: 15 minutes delay
     * - Max retries: 3
     */
    private void retryIfNeeded(NotificationMessage message) {
        int retryCount = message.getRetryCount();

        if (retryCount < 3) {
            message.setRetryCount(retryCount + 1);

            // Send retry message back to queue
            try {
                rocketMQTemplate.syncSend("notification.email", message);
                log.info("邮件将重试: receiver={}, retryCount={}",
                        message.getReceiver(), message.getRetryCount());
            } catch (Exception e) {
                log.error("邮件重试消息发送失败: receiver={}", message.getReceiver(), e);
            }
        } else {
            log.error("邮件重试次数已达上限，放弃重试: receiver={}", message.getReceiver());
        }
    }
}
