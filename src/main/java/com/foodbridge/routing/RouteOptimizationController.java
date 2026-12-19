package com.foodbridge.routing;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/volunteers/me/routes")
@RequiredArgsConstructor
public class RouteOptimizationController {
    private final RouteOptimizationService routeService;

    @GetMapping
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<List<RouteOptimizationService.RoutePlanDto>> list(
        @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(routeService.listMyRoutes(user));
    }

    @PostMapping("/optimize")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<RouteOptimizationService.RoutePlanDto> optimize(
        @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(routeService.optimizeMyRoute(user));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<RouteOptimizationService.RoutePlanDto> getById(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        return ResponseEntity.ok(routeService.getMyRoute(user, id));
    }
}
