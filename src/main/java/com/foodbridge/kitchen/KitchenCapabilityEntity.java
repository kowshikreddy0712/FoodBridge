package com.foodbridge.kitchen;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "kitchen_capabilities")
public class KitchenCapabilityEntity {
    @Id
    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "max_capacity", nullable = false, precision = 12, scale = 3)
    private BigDecimal maxCapacity = new BigDecimal("200.000");

    @Column(name = "available_capacity", nullable = false, precision = 12, scale = 3)
    private BigDecimal availableCapacity = new BigDecimal("200.000");

    @Column(name = "capacity_unit", nullable = false, length = 20)
    private String capacityUnit = "PORTION";

    @Column(name = "refrigerated_storage", nullable = false)
    private boolean refrigeratedStorage = true;

    @Column(name = "hot_holding", nullable = false)
    private boolean hotHolding = true;

    @Column(name = "ambient_storage", nullable = false)
    private boolean ambientStorage = true;

    @Column(name = "staff_available", nullable = false)
    private boolean staffAvailable = true;

    @Column(name = "accepted_categories", length = 500)
    private String acceptedCategories;

    @Column(name = "simulated_demo", nullable = false)
    private boolean simulatedDemo = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
