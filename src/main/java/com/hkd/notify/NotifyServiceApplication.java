package com.hkd.notify;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * HKD Notification Service Application
 *
 * 多渠道通知服务:
 * - Email notifications (SendGrid)
 * - SMS notifications (Twilio)
 * - Push notifications (Firebase)
 * - WebSocket push (real-time)
 * - In-app messages
 *
 * @author HKD Team
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableAsync
@EnableScheduling
@MapperScan("com.hkd.notify.mapper")
public class NotifyServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotifyServiceApplication.class, args);
        System.out.println("""

                ========================================
                🚀 HKD Notification Service Started
                ========================================
                📧 Email: SendGrid
                📱 SMS: Twilio
                🔔 Push: Firebase
                💬 WebSocket: Enabled
                ========================================
                """);
    }
}
