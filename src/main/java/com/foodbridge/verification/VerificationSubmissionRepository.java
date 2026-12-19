package com.foodbridge.verification;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationSubmissionRepository
    extends JpaRepository<VerificationSubmissionEntity, VerificationSubmissionId> {
    List<VerificationSubmissionEntity> findByIdPickupId(Long pickupId);
}
