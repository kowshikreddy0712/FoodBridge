package com.foodbridge.waste;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WasteRecoveryFacilityRepository extends JpaRepository<WasteRecoveryFacilityEntity, Long> {
    List<WasteRecoveryFacilityEntity> findAllByOrderByNameAsc();
}
