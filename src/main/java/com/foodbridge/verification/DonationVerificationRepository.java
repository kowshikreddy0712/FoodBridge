package com.foodbridge.verification;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DonationVerificationRepository extends JpaRepository<DonationVerificationEntity, Long> {
    Optional<DonationVerificationEntity> findByPickupId(Long pickupId);
    List<DonationVerificationEntity> findByPickupIdIn(Collection<Long> pickupIds);
}
