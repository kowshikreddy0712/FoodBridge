package com.foodbridge.waste;

import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.waste.WasteDiversionService.CreateDiversionRequest;
import com.foodbridge.waste.WasteDiversionService.DiversionRecordDto;
import com.foodbridge.waste.WasteDiversionService.FacilityDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WasteDiversionController {
    private final WasteDiversionService wasteDiversionService;

    @GetMapping("/waste-facilities")
    public ResponseEntity<List<FacilityDto>> listFacilities(
        @RequestParam(required = false) String area,
        @RequestParam(required = false) String facilityType,
        @RequestParam(required = false) String wasteCategory) {
        return ResponseEntity.ok(wasteDiversionService.listFacilities(area, facilityType, wasteCategory));
    }

    @PostMapping("/waste-diversions")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<DiversionRecordDto> recordDiversion(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateDiversionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(wasteDiversionService.recordDiversion(user, req));
    }

    @GetMapping("/waste-diversions/me")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<List<DiversionRecordDto>> listMyDiversions(
        @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(wasteDiversionService.listMyDiversions(user));
    }
}
