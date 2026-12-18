package com.foodbridge.notification;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditEventRepository auditEventRepository;
    private final Clock clock;

    public AuditService(AuditEventRepository auditEventRepository, Clock clock) {
        this.auditEventRepository = auditEventRepository;
        this.clock = clock;
    }

    @Transactional
    public void record(
        String entityType,
        Long entityId,
        Long actorUserId,
        String action,
        String fromState,
        String toState,
        String details
    ) {
        auditEventRepository.save(new AuditEvent(
            entityType, entityId, actorUserId, action, fromState, toState, details, clock.instant()
        ));
    }
}
