package com.foodbridge.common.audit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DomainEventRepository extends JpaRepository<DomainEventEntity, Long> {
    List<DomainEventEntity> findByAggregateTypeAndAggregateIdOrderByOccurredAtAsc(
        String aggregateType, String aggregateId);
}
