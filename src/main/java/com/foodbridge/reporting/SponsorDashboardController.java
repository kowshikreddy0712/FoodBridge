package com.foodbridge.reporting;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/sponsor")
public class SponsorDashboardController {

    public record SponsorMetricResponse(
        String partnerName,
        String category,
        double totalSurplusDonatedKg,
        int totalMealsProvided,
        double carbonOffsetKgCo2,
        double waterSavedLiters,
        double estimatedTaxDeductibleValueInr,
        String esgBadge
    ) {}

    @GetMapping
    @PreAuthorize("hasRole('DONOR') or hasRole('ADMIN')")
    public ResponseEntity<List<SponsorMetricResponse>> getSponsorMetrics() {
        List<SponsorMetricResponse> sponsors = List.of(
            new SponsorMetricResponse(
                "Reliance Fresh Supermarkets (AP)",
                "Supermarket Chain",
                14250.0,
                28500,
                35625.5,
                142500.0,
                855000.0,
                "Gold ESG Impact Leader"
            ),
            new SponsorMetricResponse(
                "Ratnadeep Retail Stores",
                "Grocery & Produce",
                8900.0,
                17800,
                22250.0,
                89000.0,
                534000.0,
                "Silver Sustainability Partner"
            ),
            new SponsorMetricResponse(
                "Grand Hyderabad & Vijayawada Caterers",
                "Event Catering",
                5400.0,
                10800,
                13500.0,
                54000.0,
                324000.0,
                "Community Care Award"
            )
        );
        return ResponseEntity.ok(sponsors);
    }
}
