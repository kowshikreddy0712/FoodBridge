package com.foodbridge.discovery;

import com.foodbridge.auth.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/discovery/restaurants")
@RequiredArgsConstructor
public class SmartDiscoveryController {
    private final SmartDiscoveryService discoveryService;

    @GetMapping
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<SmartDiscoveryService.DiscoveryResponse> list(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String area,
        @RequestParam(required = false) Double maxDistanceKm,
        @RequestParam(defaultValue = "score") String sort) {
        return ResponseEntity.ok(discoveryService.discover(user, q, area, maxDistanceKm, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<SmartDiscoveryService.RestaurantRecommendation> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(discoveryService.getById(user, id));
    }
}
