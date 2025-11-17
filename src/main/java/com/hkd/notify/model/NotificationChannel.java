package com.hkd.notify.model;

/**
 * Notification Channel Enum
 *
 * @author HKD Team
 */
public enum NotificationChannel {
    /**
     * Email notification
     */
    EMAIL,

    /**
     * SMS notification
     */
    SMS,

    /**
     * Push notification (Firebase FCM / APNs)
     */
    PUSH,

    /**
     * WebSocket real-time push
     */
    WEBSOCKET,

    /**
     * In-app message
     */
    INAPP
}
