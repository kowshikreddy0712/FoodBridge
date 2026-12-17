package com.foodbridge.listing;

import jakarta.validation.Valid;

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

import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.listing.FoodListingService.CreateListingRequest;
import com.foodbridge.listing.FoodListingService.ListingResponse;
import com.foodbridge.listing.FoodListingService.PublishListingRequest;
import com.foodbridge.listing.FoodListingService.UpdateListingRequest;

@RestController
@RequestMapping("/api/listings")
public class FoodListingController {
    private final FoodListingService listingService;

    public FoodListingController(FoodListingService listingService) {
        this.listingService = listingService;
    }

    @PostMapping
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingResponse> create(
        @Valid @RequestBody CreateListingRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(listingService.create(request, principal));
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingResponse> publish(
        @PathVariable Long id,
        @RequestBody(required = false) PublishListingRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(listingService.publish(id, request, principal));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ListingResponse>> search(
        @RequestParam(required = false) ListingStatus status,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String pickupArea,
        @RequestParam(required = false) Long donorOrgId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(listingService.search(status, category, pickupArea, donorOrgId, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateListingRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(listingService.update(id, request, principal));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<ListingResponse> cancel(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(listingService.cancel(id, principal));
    }
}
