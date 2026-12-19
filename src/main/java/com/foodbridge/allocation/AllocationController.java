package com.foodbridge.allocation;

import com.foodbridge.auth.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings/{id}/allocation-recommendations")
@RequiredArgsConstructor
public class AllocationController {
    private final AllocationService allocationService;

    @GetMapping
    public ResponseEntity<AllocationService.AllocationPlanDto> recommend(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(allocationService.recommendSplits(user, id));
    }
}
