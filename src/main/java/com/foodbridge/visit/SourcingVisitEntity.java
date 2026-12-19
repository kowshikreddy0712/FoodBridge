package com.foodbridge.visit;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sourcing_visits")
public class SourcingVisitEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "volunteer_user_id", nullable = false)
    private Long volunteerUserId;

    @Column(name = "prospect_id")
    private Long prospectId;

    @Column(name = "donor_org_id")
    private Long donorOrgId;

    @Column(name = "visited_at", nullable = false)
    private Instant visitedAt;

    @Column(nullable = false, length = 30)
    private String outcome;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String feedback;

    @Column(name = "collected_qty", precision = 12, scale = 3)
    private BigDecimal collectedQty;

    @Column(name = "collected_unit", length = 20)
    private String collectedUnit;

    @Column(name = "stock_listing_id")
    private Long stockListingId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
