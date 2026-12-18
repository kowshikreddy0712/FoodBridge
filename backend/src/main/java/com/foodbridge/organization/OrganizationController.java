package com.foodbridge.organization;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.organization.OrganizationService.OrganizationResponse;
import com.foodbridge.organization.OrganizationService.VerifyOrganizationRequest;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<OrganizationResponse>> list(
        @RequestParam(required = false) VerificationStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(organizationService.listOrganizations(status, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizationResponse> get(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(organizationService.getOrganization(id, principal));
    }

    @PatchMapping("/{id}/verification")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrganizationResponse> verify(
        @PathVariable Long id,
        @Valid @RequestBody VerifyOrganizationRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(organizationService.verifyOrganization(id, request, principal.userId()));
    }
}
