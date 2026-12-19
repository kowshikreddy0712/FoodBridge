package com.foodbridge.common.audit;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DomainEventWriter {
    private final DomainEventRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public void record(String aggregateType, String aggregateId, Long actorUserId,
                       String fromState, String toState, Map<String, Object> payload) {
        DomainEventEntity event = new DomainEventEntity();
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setActorUserId(actorUserId);
        event.setFromState(fromState);
        event.setToState(toState);
        event.setOccurredAt(clock.instant());
        String traceId = MDC.get("traceId");
        event.setCorrelationId(traceId != null && !traceId.isBlank() ? traceId : UUID.randomUUID().toString());
        event.setPayloadJson(toJson(payload));
        repository.save(event);
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload == null ? Map.of() : payload);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }
}
