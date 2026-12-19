package com.foodbridge.feasibility;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rescue")
@RequiredArgsConstructor
public class RescueFeasibilityController {
    private final RescueFeasibilityService feasibilityService;

    @PostMapping("/feasibility")
    public ResponseEntity<RescueFeasibilityService.FeasibilityResult> evaluate(
        @RequestBody RescueFeasibilityService.FeasibilityRequest request) {
        return ResponseEntity.ok(feasibilityService.evaluate(request));
    }
}
