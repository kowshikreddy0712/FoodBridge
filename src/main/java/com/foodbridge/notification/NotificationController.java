package com.foodbridge.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<NotificationPageDto> list(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        Page<NotificationEntity> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
            user.userId(), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        long unreadCount = notificationRepository.countByUserIdAndReadAtIsNull(user.userId());
        List<NotificationDto> items = result.getContent().stream().map(this::toDto).toList();
        return ResponseEntity.ok(new NotificationPageDto(
            items, result.getTotalElements(), result.getTotalPages(), unreadCount));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<NotificationDto> markRead(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        NotificationEntity entity = notificationRepository.findByIdAndUserId(id, user.userId())
            .orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (entity.getReadAt() == null) {
            entity.setReadAt(clock.instant());
            entity = notificationRepository.save(entity);
        }
        return ResponseEntity.ok(toDto(entity));
    }

    @PatchMapping("/read-all")
    @Transactional
    public ResponseEntity<Map<String, Integer>> markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
        Instant now = clock.instant();
        List<NotificationEntity> unread = notificationRepository.findByUserIdAndReadAtIsNull(user.userId());
        for (NotificationEntity item : unread) {
            item.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        return ResponseEntity.ok(Map.of("updated", unread.size()));
    }

    private NotificationDto toDto(NotificationEntity entity) {
        Map<String, Object> parsed = parsePayload(entity.getPayloadJson());
        return new NotificationDto(
            entity.getId(),
            entity.getType(),
            String.valueOf(parsed.getOrDefault("title", "Notification")),
            String.valueOf(parsed.getOrDefault("message", "")),
            entity.getReadAt(),
            entity.getCreatedAt()
        );
    }

    private Map<String, Object> parsePayload(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    public record NotificationDto(
        Long id,
        String type,
        String title,
        String message,
        Instant readAt,
        Instant createdAt
    ) {}

    public record NotificationPageDto(
        List<NotificationDto> items,
        long totalElements,
        int totalPages,
        long unreadCount
    ) {}
}
