package com.foodbridge.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.listing.ListingUnit;

public record ImpactReportDto(
    Instant from,
    Instant to,
    Long scopedOrgId,
    String categoryFilter,
    SummaryMetrics summary,
    List<UnitMetrics> byUnit,
    StatusFunnel funnel,
    List<CategoryMetrics> byCategory,
    List<DailyTrendPoint> dailyTrend,
    List<DiscrepancyItem> discrepancies,
    String sdgNote
) {
    public record SummaryMetrics(
        long listingsPublishedCount,
        long reservationsCount,
        long completedPickups,
        long verifiedDonationsCount,
        long disputedDonationsCount,
        long overdueVerificationsCount,
        long expiredListingsCount,
        Double averageTimeToCollectionMinutes
    ) {}

    public record UnitMetrics(
        ListingUnit unit,
        BigDecimal listedQty,
        BigDecimal reservedQty,
        BigDecimal verifiedQty,
        BigDecimal disputedQty,
        BigDecimal collectedUnverifiedQty,
        BigDecimal expiredQty,
        BigDecimal unfulfilledQty,
        Double estimatedMeals,
        String mealsEstimateAssumption
    ) {}

    public record StatusFunnel(
        long draftListings,
        long availableListings,
        long expiredListings,
        long cancelledListings,
        long reservedReservations,
        long pickupConfirmedReservations,
        long collectedReservations,
        long verifiedReservations,
        long disputedReservations
    ) {}

    public record CategoryMetrics(
        String category,
        ListingUnit unit,
        BigDecimal listedQty,
        BigDecimal verifiedQty
    ) {}

    public record DailyTrendPoint(
        String date,
        BigDecimal listedQty,
        BigDecimal verifiedQty,
        long verifiedCount
    ) {}

    public record DiscrepancyItem(
        Long pickupId,
        Long reservationId,
        String listingTitle,
        ListingUnit unit,
        BigDecimal requestedQty,
        BigDecimal donorConfirmedQty,
        BigDecimal recipientConfirmedQty,
        String discrepancyNote,
        String status
    ) {}
}
