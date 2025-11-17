package com.hkd.notify.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket Handler for Real-time Notifications
 *
 * Maintains user sessions and pushes notifications in real-time
 *
 * @author HKD Team
 */
@Component
@Slf4j
public class NotificationWebSocketHandler extends TextWebSocketHandler {

    // Store user sessions: userId -> WebSocketSession
    private final Map<String, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // Extract userId from query parameter or header
        String userId = extractUserId(session);

        if (userId != null) {
            userSessions.put(userId, session);
            log.info("WebSocket连接已建立: userId={}, sessionId={}",
                    userId, session.getId());
        } else {
            log.warn("WebSocket连接缺少userId参数: sessionId={}", session.getId());
            session.close(CloseStatus.BAD_DATA);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // Handle incoming messages from client (e.g., heartbeat)
        String userId = extractUserId(session);
        log.debug("收到WebSocket消息: userId={}, message={}", userId, message.getPayload());

        // Echo back (or handle specific commands)
        session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String userId = extractUserId(session);

        if (userId != null) {
            userSessions.remove(userId);
            log.info("WebSocket连接已关闭: userId={}, status={}", userId, status);
        }
    }

    /**
     * Push notification to specific user
     *
     * @param userId  User ID
     * @param message Notification message (JSON)
     */
    public void pushToUser(String userId, String message) {
        WebSocketSession session = userSessions.get(userId);

        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
                log.debug("WebSocket推送成功: userId={}, message={}", userId, message);
            } catch (IOException e) {
                log.error("WebSocket推送失败: userId={}", userId, e);
                // Remove dead session
                userSessions.remove(userId);
            }
        } else {
            log.debug("用户未连接WebSocket: userId={}", userId);
        }
    }

    /**
     * Extract userId from WebSocket session
     * Expects query parameter: ws://host:port/ws/notifications?userId=xxx
     */
    private String extractUserId(WebSocketSession session) {
        String query = session.getUri().getQuery();

        if (query != null && query.contains("userId=")) {
            String[] params = query.split("&");
            for (String param : params) {
                if (param.startsWith("userId=")) {
                    return param.substring(7);
                }
            }
        }

        return null;
    }

    /**
     * Get connected users count
     */
    public int getConnectedUsersCount() {
        return userSessions.size();
    }
}
