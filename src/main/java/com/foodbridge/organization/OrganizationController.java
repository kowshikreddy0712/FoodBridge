package com.foodbridge.organization;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.organization.dto.OrganizationDto;
import com.foodbridge.organization.dto.SelfVerifyOrganizationRequest;
import com.foodbridge.organization.dto.VerifyOrganizationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
public class OrganizationController {
    private final OrganizationService organizationService;

    @GetMapping
    public ResponseEntity<List<OrganizationDto>> list(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(required = false) VerificationStatus status) {
        return ResponseEntity.ok(organizationService.list(user, status));
    }

    @GetMapping("/donors")
    public ResponseEntity<List<OrganizationDto>> listApprovedDonors() {
        return ResponseEntity.ok(organizationService.listApprovedByType(OrganizationType.DONOR_ORG));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizationDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(organizationService.getById(user, id));
    }

    @PostMapping("/me/verify")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<OrganizationDto> selfVerify(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody SelfVerifyOrganizationRequest request) {
        return ResponseEntity.ok(organizationService.selfVerify(user, request));
    }

    @PatchMapping("/{id}/verification")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrganizationDto> verify(
        @AuthenticationPrincipal AuthenticatedUser admin,
        @PathVariable Long id,
        @Valid @RequestBody VerifyOrganizationRequest request) {
        return ResponseEntity.ok(organizationService.verify(admin, id, request));
    }
}
