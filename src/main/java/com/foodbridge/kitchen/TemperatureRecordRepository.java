package com.foodbridge.kitchen;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TemperatureRecordRepository extends JpaRepository<TemperatureRecordEntity, Long> {
    List<TemperatureRecordEntity> findByBatchIdOrderByRecordedAtDesc(Long batchId);
}
