package com.foodbridge.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.exception.ApiException;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public NotificationService(
        NotificationRepository notificationRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public void notifyUser(Long userId, String type, String title, String message, Long referenceId) {
        Instant now = clock.instant();
        notificationRepository.save(new Notification(userId, type, title, message, referenceId, now));
    }

    @Transactional
    public void notifyOrganization(Long orgId, String type, String title, String message, Long referenceId) {
        List<User> members = userRepository.findByOrganizationId(orgId);
        Instant now = clock.instant();
        for (User member : members) {
            notificationRepository.save(new Notification(member.getId(), type, title, message, referenceId, now));
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getMyNotifications(Long userId, int page, int size) {
        var result = notificationRepository
            .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
            .map(NotificationResponse::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw ApiException.forbidden("Cannot modify another user's notification");
        }
        notification.markRead(clock.instant());
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    public record NotificationResponse(
        Long id,
        String type,
        String title,
        String message,
        Long referenceId,
        Instant readAt,
        Instant createdAt
    ) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(
                n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getReferenceId(), n.getReadAt(), n.getCreatedAt()
            );
        }
    }
}
