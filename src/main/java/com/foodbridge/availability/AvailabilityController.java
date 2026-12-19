package com.foodbridge.availability;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.pickup.VolunteerProfileEntity;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AvailabilityController {
    private final AvailabilityService availabilityService;

    @GetMapping("/api/organizations/me/availability")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<AvailabilityService.OrganizationAvailabilityDto> getMyAvailability(
        @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(availabilityService.getMyAvailability(user));
    }

    @PutMapping("/api/organizations/me/availability")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<AvailabilityService.OrganizationAvailabilityDto> putMyAvailability(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody List<AvailabilityService.ReceivingWindowInput> windows) {
        return ResponseEntity.ok(availabilityService.putMyAvailability(user, windows));
    }

    @PostMapping("/api/organizations/me/availability/overrides")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT')")
    public ResponseEntity<OrganizationAvailabilityOverrideEntity> addOverride(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody AvailabilityService.AvailabilityOverrideInput input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(availabilityService.addOverride(user, input));
    }

    @GetMapping("/api/volunteers/me/shifts")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<List<VolunteerShiftEntity>> getMyShifts(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(availabilityService.getMyShifts(user));
    }

    @PostMapping("/api/volunteers/me/shifts")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<VolunteerShiftEntity> createShift(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody AvailabilityService.CreateShiftInput input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(availabilityService.createShift(user, input));
    }

    @PatchMapping("/api/volunteers/me/availability")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<VolunteerProfileEntity> updateVolunteerAvailability(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody VolunteerAvailabilityPatch patch) {
        return ResponseEntity.ok(availabilityService.updateVolunteerAvailability(
            user, patch.availableForSourcing(), patch.nightRescueAvailable()));
    }

    public record VolunteerAvailabilityPatch(boolean availableForSourcing, boolean nightRescueAvailable) {}
}
