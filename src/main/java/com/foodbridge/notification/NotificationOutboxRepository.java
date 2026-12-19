package com.foodbridge.notification;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutboxEntity, Long> {
    boolean existsByDedupeKey(String dedupeKey);

    @Query("""
        SELECT o FROM NotificationOutboxEntity o
        WHERE o.status = :status
          AND (o.nextAttemptAt IS NULL OR o.nextAttemptAt <= :now)
        ORDER BY o.createdAt ASC
        """)
    List<NotificationOutboxEntity> findReady(@Param("status") OutboxStatus status, @Param("now") Instant now);
}
