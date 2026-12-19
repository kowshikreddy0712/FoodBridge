package com.foodbridge.organization;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.dto.OrganizationDto;
import com.foodbridge.organization.dto.SelfVerifyOrganizationRequest;
import com.foodbridge.organization.dto.VerifyOrganizationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrganizationService {
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationPolicy organizationPolicy;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<OrganizationDto> list(AuthenticatedUser user, VerificationStatus status) {
        if (user.role() == UserRole.ADMIN) {
            List<OrganizationEntity> orgs = status != null
                ? organizationRepository.findByVerificationStatusOrderByCreatedAtDesc(status)
                : organizationRepository.findAllByOrderByCreatedAtDesc();
            return orgs.stream().map(this::toDto).toList();
        }
        return memberRepository.findByIdUserId(user.userId()).stream()
            .map(m -> organizationRepository.findById(m.getId().getOrgId()).orElse(null))
            .filter(org -> org != null && (status == null || org.getVerificationStatus() == status))
            .map(this::toDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public OrganizationDto getById(AuthenticatedUser user, Long orgId) {
        return toDto(organizationPolicy.requireReadableOrganization(user, orgId));
    }

    @Transactional(readOnly = true)
    public List<OrganizationDto> listApprovedByType(OrganizationType type) {
        return organizationRepository.findByTypeAndVerificationStatus(type, VerificationStatus.APPROVED)
            .stream().map(this::toDto).toList();
    }

    @Transactional
    public OrganizationDto verify(AuthenticatedUser admin, Long orgId, VerifyOrganizationRequest request) {
        if (admin.role() != UserRole.ADMIN) {
            throw ApiException.forbidden("ADMIN_REQUIRED", "Only admins can verify organizations");
        }
        if (request.verificationStatus() == VerificationStatus.PENDING) {
            throw ApiException.unprocessable("INVALID_VERIFICATION_TARGET",
                "Cannot transition organization back to PENDING");
        }
        OrganizationEntity org = organizationRepository.findById(orgId)
            .orElseThrow(() -> ApiException.notFound("Organization not found"));

        VerificationStatus from = org.getVerificationStatus();
        Instant now = clock.instant();
        org.setVerificationStatus(request.verificationStatus());
        org.setUpdatedAt(now);
        org = organizationRepository.save(org);

        domainEventWriter.record("ORGANIZATION", String.valueOf(org.getId()), admin.userId(),
            from.name(), org.getVerificationStatus().name(),
            Map.of("notes", request.notes() == null ? "" : request.notes()));

        List<Long> memberIds = memberRepository.findByIdOrgId(org.getId()).stream()
            .map(m -> m.getId().getUserId())
            .toList();
        outboxWriter.enqueue(
            "ORG_VERIFIED:" + org.getId() + ":" + org.getVerificationStatus() + ":" + now.toEpochMilli(),
            "ORGANIZATION_VERIFICATION_UPDATED",
            memberIds,
            "Organization verification " + org.getVerificationStatus(),
            org.getName() + " status updated to " + org.getVerificationStatus()
                + (request.notes() != null && !request.notes().isBlank() ? ": " + request.notes() : ""),
            Map.of("organizationId", org.getId(), "status", org.getVerificationStatus().name())
        );

        return toDto(org);
    }

    @Transactional
    public OrganizationDto selfVerify(AuthenticatedUser user, SelfVerifyOrganizationRequest request) {
        if (user.role() != UserRole.DONOR && user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("ORG_MEMBER_REQUIRED",
                "Only donor or recipient organization owners can complete organization verification");
        }
        OrganizationEntity org = organizationPolicy.requireUserOrganization(user.userId(), null);
        if (org.getVerificationStatus() == VerificationStatus.APPROVED) {
            return toDto(org);
        }
        if (org.getVerificationStatus() != VerificationStatus.PENDING) {
            throw ApiException.forbidden("ORGANIZATION_STATUS_BLOCKED",
                "Organization in status " + org.getVerificationStatus() + " cannot be self-verified");
        }

        Instant now = clock.instant();
        org.setServiceArea(request.serviceArea().trim());
        org.setContact(request.contact().trim());
        org.setVerificationStatus(VerificationStatus.APPROVED);
        org.setUpdatedAt(now);
        org = organizationRepository.save(org);

        domainEventWriter.record("ORGANIZATION", String.valueOf(org.getId()), user.userId(),
            VerificationStatus.PENDING.name(), VerificationStatus.APPROVED.name(),
            Map.of("method", "OWNER_COMPLIANCE_ATTESTATION"));

        List<Long> memberIds = memberRepository.findByIdOrgId(org.getId()).stream()
            .map(m -> m.getId().getUserId())
            .toList();
        outboxWriter.enqueue(
            "ORG_SELF_VERIFIED:" + org.getId(),
            "ORGANIZATION_VERIFICATION_UPDATED",
            memberIds,
            "Organization verified",
            org.getName() + " completed compliance verification and is now APPROVED.",
            Map.of("organizationId", org.getId(), "status", VerificationStatus.APPROVED.name())
        );
        return toDto(org);
    }

    public OrganizationDto toDto(OrganizationEntity org) {
        return new OrganizationDto(
            org.getId(),
            org.getName(),
            org.getType(),
            org.getVerificationStatus(),
            org.getServiceArea(),
            org.getContact(),
            org.getCreatedAt(),
            org.getUpdatedAt()
        );
    }
}
