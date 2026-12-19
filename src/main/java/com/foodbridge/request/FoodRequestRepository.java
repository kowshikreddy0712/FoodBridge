package com.foodbridge.request;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodRequestRepository extends JpaRepository<FoodRequestEntity, Long> {
    List<FoodRequestEntity> findByRecipientOrgIdOrderByCreatedAtDesc(Long recipientOrgId);
    List<FoodRequestEntity> findByStatusInOrderByNeededByAsc(Collection<FoodRequestStatus> statuses);
    List<FoodRequestEntity> findByCrossRegionEnabledTrueAndStatusInOrderByNeededByAsc(Collection<FoodRequestStatus> statuses);
    List<FoodRequestEntity> findByTargetDonorOrgIdOrderByCreatedAtDesc(Long targetDonorOrgId);
}
