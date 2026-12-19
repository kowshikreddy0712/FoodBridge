package com.foodbridge.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxDispatcher {
    private static final int MAX_ATTEMPTS = 5;

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationPort notificationPort;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Scheduled(fixedDelay = 3000)
    @SchedulerLock(name = "outbox_dispatcher", lockAtMostFor = "2m", lockAtLeastFor = "1s")
    @Transactional
    public void dispatchPending() {
        Instant now = clock.instant();
        List<NotificationOutboxEntity> ready = outboxRepository.findReady(OutboxStatus.PENDING, now);
        if (ready.isEmpty()) {
            return;
        }
        Set<Long> allUserIds = ready.stream()
            .flatMap(item -> extractUserIds(item).stream())
            .collect(Collectors.toSet());
        Map<Long, UserEntity> usersById = allUserIds.isEmpty() ? Map.of()
            : userRepository.findAllById(allUserIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
        for (NotificationOutboxEntity item : ready) {
            processItem(item, now, usersById);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Long> extractUserIds(NotificationOutboxEntity item) {
        try {
            Map<String, Object> payload = objectMapper.readValue(item.getPayloadJson(), new TypeReference<>() {});
            List<Number> rawUserIds = (List<Number>) payload.getOrDefault("userIds", List.of());
            List<Long> ids = new ArrayList<>(rawUserIds.size());
            for (Number numId : rawUserIds) {
                ids.add(numId.longValue());
            }
            return ids;
        } catch (Exception ex) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private void processItem(NotificationOutboxEntity item, Instant now, Map<Long, UserEntity> usersById) {
        try {
            Map<String, Object> payload = objectMapper.readValue(item.getPayloadJson(), new TypeReference<>() {});
            List<Number> rawUserIds = (List<Number>) payload.getOrDefault("userIds", List.of());
            String title = String.valueOf(payload.getOrDefault("title", "FoodBridge Alert"));
            String message = String.valueOf(payload.getOrDefault("message", ""));
            Map<String, Object> metadata = (Map<String, Object>) payload.getOrDefault("metadata", Map.of());

            Map<String, Object> notificationBody = new LinkedHashMap<>();
            notificationBody.put("title", title);
            notificationBody.put("message", message);
            notificationBody.put("metadata", metadata);
            String notificationJson = objectMapper.writeValueAsString(notificationBody);

            List<NotificationEntity> notifications = new ArrayList<>();
            List<UserEntity> recipients = new ArrayList<>();
            for (Number numId : rawUserIds) {
                Long userId = numId.longValue();
                UserEntity user = usersById.get(userId);
                if (user == null) {
                    continue;
                }
                NotificationEntity notification = new NotificationEntity();
                notification.setUserId(userId);
                notification.setType(item.getNotificationType());
                notification.setPayloadJson(notificationJson);
                notification.setCreatedAt(now);
                notifications.add(notification);
                recipients.add(user);
            }
            if (!notifications.isEmpty()) {
                notificationRepository.saveAll(notifications);
            }
            for (UserEntity user : recipients) {
                notificationPort.deliver(user.getId(), user.getEmail(), item.getNotificationType(),
                    title, message, metadata);
            }
            item.setStatus(OutboxStatus.SENT);
            item.setSentAt(now);
            item.setAttempts(item.getAttempts() + 1);
            outboxRepository.save(item);
        } catch (Exception ex) {
            int nextAttempts = item.getAttempts() + 1;
            item.setAttempts(nextAttempts);
            if (nextAttempts >= MAX_ATTEMPTS) {
                item.setStatus(OutboxStatus.FAILED);
                log.error("Outbox notification id={} failed permanently after {} attempts",
                    item.getId(), nextAttempts, ex);
            } else {
                item.setNextAttemptAt(now.plusSeconds(30L * nextAttempts));
                log.warn("Outbox notification id={} attempt {} failed, retrying",
                    item.getId(), nextAttempts, ex);
            }
            outboxRepository.save(item);
        }
    }
}
