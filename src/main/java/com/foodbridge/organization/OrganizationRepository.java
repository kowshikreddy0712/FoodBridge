package com.foodbridge.organization;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<OrganizationEntity, Long> {
    Optional<OrganizationEntity> findFirstByNameIgnoreCase(String name);
    List<OrganizationEntity> findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus status);
    long countByVerificationStatus(VerificationStatus status);
    List<OrganizationEntity> findByTypeAndVerificationStatus(OrganizationType type, VerificationStatus status);
    List<OrganizationEntity> findAllByOrderByCreatedAtDesc();
}
