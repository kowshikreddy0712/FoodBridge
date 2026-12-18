package com.foodbridge.pickup;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.pickup.PickupDtos.PickupResponse;
import com.foodbridge.pickup.PickupDtos.RouteOptimizationResponse;
import com.foodbridge.pickup.PickupDtos.VerifyHandoverRequest;

@RestController
@RequestMapping("/api/pickups")
public class PickupController {
    private final PickupService pickupService;

    public PickupController(PickupService pickupService) {
        this.pickupService = pickupService;
    }

    @GetMapping("/assigned")
    @PreAuthorize("hasRole('VOLUNTEER') or hasRole('ADMIN')")
    public ResponseEntity<List<PickupResponse>> getAssignedPickups(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(pickupService.getAssignedPickups(principal));
    }

    @PostMapping("/optimize-route")
    @PreAuthorize("hasRole('VOLUNTEER') or hasRole('ADMIN')")
    public ResponseEntity<RouteOptimizationResponse> optimizeRoute(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(pickupService.optimizeRoute(principal));
    }

    @PostMapping("/{id}/verify")
    public ResponseEntity<PickupResponse> verifyHandover(
        @PathVariable Long id,
        @Valid @RequestBody VerifyHandoverRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(pickupService.verifyHandover(id, request, principal));
    }
}
