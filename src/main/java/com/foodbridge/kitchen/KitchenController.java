package com.foodbridge.kitchen;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kitchens")
@RequiredArgsConstructor
public class KitchenController {
    private final KitchenService kitchenService;

    @GetMapping("/available")
    public ResponseEntity<List<KitchenService.AvailableKitchenDto>> listAvailable(
        @RequestParam(required = false) Instant at,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) BigDecimal requiredQty) {
        return ResponseEntity.ok(kitchenService.listAvailableKitchens(at, category, requiredQty));
    }

    @GetMapping("/me/dashboard")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<KitchenService.KitchenDashboardDto> dashboard(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(kitchenService.getMyDashboard(user));
    }

    @PutMapping("/me/capabilities")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<KitchenCapabilityEntity> updateCapabilities(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody KitchenService.UpdateCapabilitiesRequest request) {
        return ResponseEntity.ok(kitchenService.updateCapabilities(user, request));
    }

    @GetMapping("/me/inventory")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<List<FoodBatchEntity>> inventory(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(kitchenService.getMyDashboard(user).inventory());
    }

    @GetMapping("/me/incoming")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<?> incoming(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(kitchenService.getMyDashboard(user).incomingReservations());
    }

    @PostMapping("/me/receipts")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodBatchEntity> recordReceipt(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody KitchenService.RecordReceiptRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kitchenService.recordReceipt(user, request));
    }

    @PostMapping("/me/inspections")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodInspectionEntity> recordInspection(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody KitchenService.RecordInspectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kitchenService.recordInspection(user, request));
    }

    @GetMapping("/me/partnerships")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<List<KitchenService.PartnerDto>> partnerships(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(kitchenService.getMyDashboard(user).partnerships());
    }

    @PostMapping("/me/partnerships")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<KitchenService.PartnerDto> addPartnership(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody AddPartnershipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(kitchenService.createPartnership(user, request.partnerNgoOrgId()));
    }

    @PostMapping("/me/transfers")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodBatchEntity> transferOnward(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody KitchenService.OnwardTransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kitchenService.transferOnward(user, request));
    }

    public record AddPartnershipRequest(@NotNull Long partnerNgoOrgId) {}
}
