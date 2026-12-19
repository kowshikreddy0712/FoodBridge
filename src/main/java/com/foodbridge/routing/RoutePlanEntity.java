package com.foodbridge.routing;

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
@Table(name = "route_plans")
public class RoutePlanEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "volunteer_user_id", nullable = false)
    private Long volunteerUserId;

    @Column(name = "total_distance_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalDistanceKm = BigDecimal.ZERO;

    @Column(name = "baseline_distance_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal baselineDistanceKm = BigDecimal.ZERO;

    @Column(name = "distance_saved_km", nullable = false, precision = 10, scale = 2)
    private BigDecimal distanceSavedKm = BigDecimal.ZERO;

    @Column(name = "estimated_duration_min", nullable = false)
    private int estimatedDurationMin;

    @Column(name = "baseline_duration_min", nullable = false)
    private int baselineDurationMin;

    @Column(name = "time_saved_min", nullable = false)
    private int timeSavedMin;

    @Column(name = "routing_provider", nullable = false, length = 40)
    private String routingProvider;

    @Column(name = "estimated_only", nullable = false)
    private boolean estimatedOnly = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
