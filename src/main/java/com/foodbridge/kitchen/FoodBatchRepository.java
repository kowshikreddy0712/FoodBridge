package com.foodbridge.kitchen;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodBatchRepository extends JpaRepository<FoodBatchEntity, Long> {
    List<FoodBatchEntity> findByKitchenOrgIdOrderByCreatedAtDesc(Long kitchenOrgId);
    Optional<FoodBatchEntity> findByBatchCode(String batchCode);
    Optional<FoodBatchEntity> findByPassportRef(String passportRef);
}
