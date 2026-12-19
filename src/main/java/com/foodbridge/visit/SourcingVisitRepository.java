package com.foodbridge.visit;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SourcingVisitRepository extends JpaRepository<SourcingVisitEntity, Long> {
    List<SourcingVisitEntity> findByVolunteerUserIdOrderByVisitedAtDesc(Long volunteerUserId);
}
