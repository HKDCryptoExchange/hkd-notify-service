package com.hkd.notify.controller;

import com.hkd.notify.model.NotificationRequest;
import com.hkd.notify.service.NotificationService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Notification API Controller
 *
 * @author HKD Team
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Slf4j
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * Send notification
     *
     * @param request Notification request
     * @return Response
     */
    @PostMapping("/send")
    public ResponseEntity<Map<String, Object>> sendNotification(
            @Valid @RequestBody NotificationRequest request) {

        log.info("收到发送通知请求: userId={}, channel={}, template={}",
                request.getUserId(), request.getChannel(), request.getTemplateId());

        try {
            notificationService.sendNotification(request);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "通知已提交发送");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("发送通知失败", e);

            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "发送通知失败: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Health check
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "hkd-notify-service");
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }
}
