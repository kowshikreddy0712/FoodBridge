package com.foodbridge.pickup;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.pickup.dto.AssignVolunteerRequest;
import com.foodbridge.pickup.dto.ConfirmCollectionRequest;
import com.foodbridge.pickup.dto.PickupDto;
import com.foodbridge.pickup.dto.PickupSlotRequest;
import com.foodbridge.pickup.dto.VolunteerDto;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PickupController {
    private final PickupService pickupService;

    @PatchMapping("/api/reservations/{id}/pickup-slot")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<PickupDto> negotiateSlot(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody PickupSlotRequest request) {
        return ResponseEntity.ok(pickupService.negotiateSlot(user, id, request));
    }

    @PatchMapping("/api/pickups/{id}/assign-volunteer")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT','ADMIN')")
    public ResponseEntity<PickupDto> assignVolunteer(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody AssignVolunteerRequest request) {
        return ResponseEntity.ok(pickupService.assignVolunteer(user, id, request));
    }

    @GetMapping("/api/volunteers")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT','ADMIN')")
    public ResponseEntity<List<VolunteerDto>> listVolunteers() {
        return ResponseEntity.ok(pickupService.listVolunteers());
    }

    @GetMapping("/api/pickups")
    public ResponseEntity<List<PickupDto>> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(pickupService.list(user));
    }

    @GetMapping("/api/pickups/{id}")
    public ResponseEntity<PickupDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(pickupService.getById(user, id));
    }

    @PostMapping("/api/pickups/{id}/accept")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<PickupDto> accept(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(pickupService.acceptAssignment(user, id));
    }

    @PostMapping("/api/pickups/{id}/confirm-collection")
    public ResponseEntity<PickupDto> confirmCollection(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody(required = false) ConfirmCollectionRequest request) {
        return ResponseEntity.ok(pickupService.confirmCollection(user, id, request));
    }
}
