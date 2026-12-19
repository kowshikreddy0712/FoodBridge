package com.foodbridge.notification;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxWriter {
    private final NotificationOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRED)
    public void enqueue(String dedupeKey, String notificationType, List<Long> userIds,
                        String title, String message, Map<String, Object> metadata) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        if (outboxRepository.existsByDedupeKey(dedupeKey)) {
            log.debug("Skipping duplicate outbox notification for dedupeKey={}", dedupeKey);
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userIds", userIds.stream().distinct().toList());
        payload.put("title", title);
        payload.put("message", message);
        payload.put("metadata", metadata == null ? Map.of() : metadata);

        NotificationOutboxEntity entity = new NotificationOutboxEntity();
        entity.setDedupeKey(dedupeKey);
        entity.setNotificationType(notificationType);
        entity.setPayloadJson(serialize(payload));
        entity.setStatus(OutboxStatus.PENDING);
        entity.setAttempts(0);
        entity.setNextAttemptAt(clock.instant());
        entity.setCreatedAt(clock.instant());
        outboxRepository.save(entity);
    }

    private String serialize(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize notification payload", ex);
        }
    }
}
