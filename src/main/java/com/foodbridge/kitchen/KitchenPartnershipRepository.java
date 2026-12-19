package com.foodbridge.kitchen;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KitchenPartnershipRepository extends JpaRepository<KitchenPartnershipEntity, Long> {
    List<KitchenPartnershipEntity> findByKitchenOrgIdAndStatus(Long kitchenOrgId, String status);
    boolean existsByKitchenOrgIdAndPartnerNgoOrgIdAndStatus(Long kitchenOrgId, Long partnerNgoOrgId, String status);
}
