package com.foodbridge.listing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.listing.dto.CreateListingRequest;
import com.foodbridge.listing.dto.ListingDto;
import com.foodbridge.listing.dto.PublishListingRequest;
import com.foodbridge.listing.dto.UpdateListingRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {
    private final ListingService listingService;

    @PostMapping
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingDto> create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateListingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listingService.create(user, request));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingDto> publish(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody PublishListingRequest request) {
        return ResponseEntity.ok(listingService.publish(user, id, request));
    }

    @GetMapping
    public ResponseEntity<Page<ListingDto>> search(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(required = false) ListingStatus status,
        @RequestParam(required = false) String area,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) BigDecimal minQty,
        @RequestParam(required = false) AllergenStatus allergenStatus,
        @RequestParam(required = false) List<String> excludeAllergens,
        @RequestParam(required = false) Instant expiringBefore,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Boolean mine,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "urgency") String sort) {
        return ResponseEntity.ok(listingService.search(
            user, status, area, category, minQty, allergenStatus, excludeAllergens,
            expiringBefore, q, mine, page, size, sort));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(listingService.getById(user, id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingDto> update(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody UpdateListingRequest request) {
        return ResponseEntity.ok(listingService.update(user, id, request));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingDto> cancel(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(listingService.cancel(user, id));
    }

    @PostMapping("/{id}/change-requests/{requestId}/acknowledge")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<ListingDto> acknowledgeChange(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @PathVariable Long requestId) {
        return ResponseEntity.ok(listingService.respondToChangeRequest(user, id, requestId, true));
    }

    @PostMapping("/{id}/change-requests/{requestId}/reject")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<ListingDto> rejectChange(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @PathVariable Long requestId) {
        return ResponseEntity.ok(listingService.respondToChangeRequest(user, id, requestId, false));
    }
}
