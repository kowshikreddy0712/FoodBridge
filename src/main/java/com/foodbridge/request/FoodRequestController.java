package com.foodbridge.request;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.request.dto.CreateFoodRequestDto;
import com.foodbridge.request.dto.CreateOfferDto;
import com.foodbridge.request.dto.FoodRequestViewDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class FoodRequestController {
    private final FoodRequestService requestService;

    @PostMapping
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodRequestViewDto> create(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateFoodRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(user, dto));
    }

    @GetMapping
    public ResponseEntity<List<FoodRequestViewDto>> list(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(required = false) Boolean crossRegion) {
        return ResponseEntity.ok(requestService.list(user, crossRegion));
    }

    @PostMapping("/{id}/escalate-cross-region")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodRequestViewDto> escalate(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(requestService.escalateCrossRegion(user, id));
    }

    @PostMapping("/{id}/offers")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<FoodRequestViewDto.OfferViewDto> submitOffer(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody CreateOfferDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.submitOffer(user, id, dto));
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<FoodRequestViewDto> acceptOffer(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @PathVariable Long offerId) {
        return ResponseEntity.ok(requestService.acceptOffer(user, id, offerId));
    }
}
