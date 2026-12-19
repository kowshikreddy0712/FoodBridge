package com.foodbridge.notification;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MockEmailNotificationAdapter implements NotificationPort {
    @Override
    public void deliver(Long userId, String email, String notificationType, String title,
                        String message, Map<String, Object> metadata) {
        log.info("Mock email delivery userId={} email={} type={} title={} message={}",
            userId, email, notificationType, title, message);
    }
}
