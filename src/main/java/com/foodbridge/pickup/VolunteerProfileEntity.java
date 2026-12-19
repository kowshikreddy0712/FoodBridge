package com.foodbridge.pickup;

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
@Table(name = "volunteer_profiles")
public class VolunteerProfileEntity {
    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "identity_code", nullable = false, unique = true, length = 32)
    private String identityCode;

    @Column(name = "area_id")
    private Long areaId;

    @Column(name = "service_area", length = 100)
    private String serviceArea;

    @Column(name = "vehicle_type", length = 40)
    private String vehicleType;

    @Column(name = "max_capacity_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxCapacityKg = new BigDecimal("25.00");

    @Column(name = "available_for_sourcing", nullable = false)
    private boolean availableForSourcing = true;

    @Column(name = "night_rescue_available", nullable = false)
    private boolean nightRescueAvailable = false;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
