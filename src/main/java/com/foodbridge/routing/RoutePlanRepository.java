package com.foodbridge.routing;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutePlanRepository extends JpaRepository<RoutePlanEntity, Long> {
    List<RoutePlanEntity> findByVolunteerUserIdOrderByCreatedAtDesc(Long volunteerUserId);
    Optional<RoutePlanEntity> findByIdAndVolunteerUserId(Long id, Long volunteerUserId);
}
