package com.foodbridge.kitchen;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodInspectionRepository extends JpaRepository<FoodInspectionEntity, Long> {
    List<FoodInspectionEntity> findByBatchIdOrderByInspectedAtDesc(Long batchId);
}
