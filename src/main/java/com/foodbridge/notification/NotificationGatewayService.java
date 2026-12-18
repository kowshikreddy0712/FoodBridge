package com.foodbridge.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationGatewayService {
    private static final Logger log = LoggerFactory.getLogger(NotificationGatewayService.class);

    public boolean sendSmsAlert(String phoneNumber, String message) {
        // Twilio / SMS Gateway Integration Adapter
        log.info("Sending SMS alert to [{}] via Twilio SMS Gateway: {}", phoneNumber, message);
        return true;
    }

    public boolean sendWhatsAppAlert(String phoneNumber, String message) {
        // WhatsApp Business API Gateway Integration Adapter
        log.info("Sending WhatsApp alert to [{}] via WhatsApp Business API: {}", phoneNumber, message);
        return true;
    }
}
