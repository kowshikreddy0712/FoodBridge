package com.foodbridge.event;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<EventEntity, Long> {
    List<EventEntity> findByDonorOrgIdOrderByStartTimeAsc(Long donorOrgId);
    List<EventEntity> findByStatusInOrderByStartTimeAsc(List<EventStatus> statuses);
}
