package com.foodbridge.verification;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationEvidenceRepository extends JpaRepository<VerificationEvidenceEntity, Long> {
    List<VerificationEvidenceEntity> findByPickupIdOrderByCreatedAtDesc(Long pickupId);
    Optional<VerificationEvidenceEntity> findByIdAndPickupId(Long id, Long pickupId);
}
