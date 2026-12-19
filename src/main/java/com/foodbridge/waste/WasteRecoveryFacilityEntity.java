package com.foodbridge.waste;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "waste_recovery_facilities")
@Getter
@Setter
public class WasteRecoveryFacilityEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "facility_type", nullable = false, length = 40)
    private String facilityType;

    @Column(nullable = false, length = 120)
    private String area;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(name = "accepted_waste_categories", nullable = false, length = 255)
    private String acceptedWasteCategories;

    @Column(name = "max_daily_capacity_kg", nullable = false, precision = 12, scale = 3)
    private BigDecimal maxDailyCapacityKg;

    @Column(name = "contact_info", length = 160)
    private String contactInfo;

    @Column(name = "is_simulated", nullable = false, columnDefinition = "TINYINT")
    private boolean simulated = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
