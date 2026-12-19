package com.foodbridge.organization;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationPolicy {
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;

    public OrganizationEntity requireUserOrganization(Long userId, OrganizationType expectedType) {
        OrganizationMemberEntity membership = memberRepository.findFirstByIdUserId(userId)
            .orElseThrow(() -> ApiException.forbidden("NO_ORGANIZATION",
                "User does not belong to an organization"));
        OrganizationEntity org = organizationRepository.findById(membership.getId().getOrgId())
            .orElseThrow(() -> ApiException.notFound("Organization not found"));
        if (expectedType != null && org.getType() != expectedType) {
            throw ApiException.forbidden("WRONG_ORGANIZATION_TYPE",
                "Operation requires organization type " + expectedType);
        }
        return org;
    }

    public OrganizationEntity requireApprovedOrganization(Long userId, OrganizationType expectedType) {
        OrganizationEntity org = requireUserOrganization(userId, expectedType);
        if (org.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw ApiException.forbidden("ORGANIZATION_NOT_APPROVED",
                "Organization must be APPROVED before performing this action (current: "
                    + org.getVerificationStatus() + ")");
        }
        return org;
    }

    public OrganizationEntity requireReadableOrganization(AuthenticatedUser user, Long orgId) {
        OrganizationEntity org = organizationRepository.findById(orgId)
            .orElseThrow(() -> ApiException.notFound("Organization not found"));
        if (user.role() == UserRole.ADMIN) {
            return org;
        }
        if (!memberRepository.existsByIdOrgIdAndIdUserId(orgId, user.userId())) {
            throw ApiException.notFound("Organization not found");
        }
        return org;
    }
}
