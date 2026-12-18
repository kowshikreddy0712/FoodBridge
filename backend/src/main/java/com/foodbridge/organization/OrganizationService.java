package com.foodbridge.organization;

import java.time.Clock;
import java.time.Instant;

import jakarta.validation.constraints.NotNull;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.notification.AuditService;
import com.foodbridge.notification.NotificationService;

@Service
public class OrganizationService {
    private final OrganizationRepository organizationRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock clock;

    public OrganizationService(
        OrganizationRepository organizationRepository,
        NotificationService notificationService,
        AuditService auditService,
        Clock clock
    ) {
        this.organizationRepository = organizationRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<OrganizationResponse> listOrganizations(VerificationStatus status, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Organization> result = status != null
            ? organizationRepository.findByVerificationStatus(status, pageable)
            : organizationRepository.findAll(pageable);
        return PageResponse.from(result.map(OrganizationResponse::from));
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getOrganization(Long id, UserPrincipal principal) {
        Organization org = findOrThrow(id);
        boolean isAdmin = principal.role() == UserRole.ADMIN;
        boolean isMember = principal.organizationId() != null && principal.organizationId().equals(id);
        if (!isAdmin && !isMember && !org.isApproved()) {
            throw ApiException.forbidden("Access denied to unapproved organization details");
        }
        return OrganizationResponse.from(org);
    }

    @Transactional
    public OrganizationResponse verifyOrganization(Long id, VerifyOrganizationRequest request, Long adminUserId) {
        Organization org = findOrThrow(id);
        VerificationStatus from = org.getVerificationStatus();
        org.updateVerification(request.status(), clock.instant());
        org = organizationRepository.save(org);

        auditService.record(
            "ORGANIZATION", org.getId(), adminUserId,
            "VERIFY_ORGANIZATION", from.name(), request.status().name(),
            request.reason()
        );
        notificationService.notifyOrganization(
            org.getId(),
            "ORG_VERIFICATION",
            "Organization verification updated",
            "Organization '" + org.getName() + "' status changed to " + request.status(),
            org.getId()
        );
        return OrganizationResponse.from(org);
    }

    public Organization requireApprovedOrganization(Long orgId, OrganizationType expectedType) {
        if (orgId == null) {
            throw ApiException.forbidden("User is not associated with an organization");
        }
        Organization org = findOrThrow(orgId);
        if (org.getType() != expectedType) {
            throw ApiException.forbidden("Organization type must be " + expectedType);
        }
        if (!org.isApproved()) {
            throw ApiException.forbidden("Organization must be APPROVED before performing this action");
        }
        return org;
    }

    public Organization findOrThrow(Long id) {
        return organizationRepository.findById(id)
            .orElseThrow(() -> ApiException.notFound("Organization not found"));
    }

    public record VerifyOrganizationRequest(
        @NotNull VerificationStatus status,
        String reason
    ) {}

    public record OrganizationResponse(
        Long id,
        String name,
        OrganizationType type,
        VerificationStatus verificationStatus,
        String serviceArea,
        String contactInfo,
        String imageUrl,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static OrganizationResponse from(Organization org) {
            return new OrganizationResponse(
                org.getId(),
                org.getName(),
                org.getType(),
                org.getVerificationStatus(),
                org.getServiceArea(),
                org.getContactInfo(),
                org.getImageUrl(),
                org.getCreatedAt(),
                org.getUpdatedAt()
            );
        }
    }
}
