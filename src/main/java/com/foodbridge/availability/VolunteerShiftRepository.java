package com.foodbridge.availability;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VolunteerShiftRepository extends JpaRepository<VolunteerShiftEntity, Long> {
    List<VolunteerShiftEntity> findByUserIdOrderByShiftStartAsc(Long userId);
    List<VolunteerShiftEntity> findByStatusAndShiftStartLessThanEqualAndShiftEndGreaterThanEqual(
        String status, Instant start, Instant end);
}
