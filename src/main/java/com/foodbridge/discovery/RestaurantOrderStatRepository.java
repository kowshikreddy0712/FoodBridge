package com.foodbridge.discovery;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RestaurantOrderStatRepository extends JpaRepository<RestaurantOrderStatEntity, Long> {
    List<RestaurantOrderStatEntity> findByDonorOrgIdOrderByRecordedAtDesc(Long donorOrgId);
    List<RestaurantOrderStatEntity> findByDonorOrgIdInOrderByRecordedAtDesc(Collection<Long> donorOrgIds);
    Optional<RestaurantOrderStatEntity> findFirstByDonorOrgIdOrderByRecordedAtDesc(Long donorOrgId);
}
