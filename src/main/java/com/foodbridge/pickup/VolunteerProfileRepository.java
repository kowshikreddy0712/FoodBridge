package com.foodbridge.pickup;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VolunteerProfileRepository extends JpaRepository<VolunteerProfileEntity, Long> {
    List<VolunteerProfileEntity> findByNightRescueAvailableTrue();
    List<VolunteerProfileEntity> findByAvailableForSourcingTrue();
}
