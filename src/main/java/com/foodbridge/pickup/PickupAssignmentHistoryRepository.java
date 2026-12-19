package com.foodbridge.pickup;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PickupAssignmentHistoryRepository extends JpaRepository<PickupAssignmentHistoryEntity, Long> {
    List<PickupAssignmentHistoryEntity> findByPickupIdOrderByOccurredAtAsc(Long pickupId);
}
