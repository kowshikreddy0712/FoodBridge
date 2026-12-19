package com.foodbridge.availability;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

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
@Table(name = "organization_receiving_windows")
public class OrganizationReceivingWindowEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "day_of_week", nullable = false, columnDefinition = "TINYINT")
    private int dayOfWeek;

    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    @Column(name = "closes_next_day", nullable = false)
    private boolean closesNextDay = false;

    @Column(name = "night_receiving_available", nullable = false)
    private boolean nightReceivingAvailable = false;

    @Column(name = "max_receiving_capacity", nullable = false, precision = 12, scale = 3)
    private BigDecimal maxReceivingCapacity = new BigDecimal("100.000");

    @Column(name = "available_capacity", nullable = false, precision = 12, scale = 3)
    private BigDecimal availableCapacity = new BigDecimal("100.000");

    @Column(name = "capacity_unit", nullable = false, length = 20)
    private String capacityUnit = "PORTION";

    @Column(name = "accepted_categories", length = 500)
    private String acceptedCategories;

    @Column(name = "dietary_restrictions", length = 255)
    private String dietaryRestrictions;

    @Column(name = "immediate_distribution", nullable = false)
    private boolean immediateDistribution = true;

    @Column(name = "storage_capabilities", length = 255)
    private String storageCapabilities;

    @Column(name = "last_confirmed_at", nullable = false)
    private Instant lastConfirmedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
