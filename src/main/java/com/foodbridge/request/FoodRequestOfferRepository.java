package com.foodbridge.request;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodRequestOfferRepository extends JpaRepository<FoodRequestOfferEntity, Long> {
    List<FoodRequestOfferEntity> findByRequestIdOrderByCreatedAtDesc(Long requestId);
    List<FoodRequestOfferEntity> findByRequestIdInOrderByCreatedAtDesc(Collection<Long> requestIds);
    List<FoodRequestOfferEntity> findByDonorOrgIdOrderByCreatedAtDesc(Long donorOrgId);
}
