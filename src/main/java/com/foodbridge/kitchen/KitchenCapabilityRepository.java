package com.foodbridge.kitchen;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KitchenCapabilityRepository extends JpaRepository<KitchenCapabilityEntity, Long> {
    List<KitchenCapabilityEntity> findByStaffAvailableTrue();
}
