package com.foodbridge.feedback;

import java.util.Optional;

import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NgoFeedbackRepository extends JpaRepository<NgoFeedback, Long> {
    Optional<NgoFeedback> findByOrganizationId(Long organizationId);

    boolean existsByOrganizationId(Long organizationId);

    @Query("""
        select f from NgoFeedback f, OrganizationEntity o
        where f.organizationId = o.id
          and f.publicConsent = true
          and o.verificationStatus = :verificationStatus
          and o.type = :organizationType
        order by f.updatedAt desc, f.id desc
        """)
    Page<NgoFeedback> findPublicFeedback(
        @Param("verificationStatus") VerificationStatus verificationStatus,
        @Param("organizationType") OrganizationType organizationType,
        Pageable pageable);
}
