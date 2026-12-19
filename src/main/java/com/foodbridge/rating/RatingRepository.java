package com.foodbridge.rating;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingRepository extends JpaRepository<RatingEntity, Long> {
    List<RatingEntity> findByRatedOrgIdOrderByCreatedAtDesc(Long ratedOrgId);
    boolean existsByRaterUserIdAndReservationId(Long raterUserId, Long reservationId);
}
