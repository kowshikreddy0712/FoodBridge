package com.foodbridge.organization;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Page<Organization> findByVerificationStatus(VerificationStatus status, Pageable pageable);
}
