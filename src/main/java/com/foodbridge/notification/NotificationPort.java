package com.foodbridge.notification;

import java.util.Map;

public interface NotificationPort {
    void deliver(Long userId, String email, String notificationType, String title,
                 String message, Map<String, Object> metadata);
}
