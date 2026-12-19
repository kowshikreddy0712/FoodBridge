package com.foodbridge.waste;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WasteDiversionRecordRepository extends JpaRepository<WasteDiversionRecordEntity, Long> {
    List<WasteDiversionRecordEntity> findByDonorOrgIdOrderByDivertedAtDesc(Long donorOrgId);
}
