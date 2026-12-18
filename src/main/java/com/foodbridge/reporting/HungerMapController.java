package com.foodbridge.reporting;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

import com.foodbridge.common.config.UserPrincipal;

@RestController
@RequestMapping("/api/reports/hunger-map")
public class HungerMapController {
    private final HungerMapService hungerMapService;

    public HungerMapController(HungerMapService hungerMapService) {
        this.hungerMapService = hungerMapService;
    }

    @GetMapping
    public ResponseEntity<List<HungerMapService.DistrictHungerData>> getAndhraPradeshHungerMap() {
        return ResponseEntity.ok(hungerMapService.getDistrictSummary());
    }

    @PostMapping("/requirements")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<HungerMapService.DailyRequirementResponse> reportDailyRequirement(
        @Valid @RequestBody HungerMapService.DailyRequirementRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(hungerMapService.submitDailyRequirement(request, principal));
    }
}
