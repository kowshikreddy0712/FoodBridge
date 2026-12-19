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
@Table(name = "route_stops")
public class RouteStopEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_plan_id", nullable = false)
    private Long routePlanId;

    @Column(name = "stop_order", nullable = false)
    private int stopOrder;

    @Column(name = "pickup_id", nullable = false)
    private Long pickupId;

    @Column(name = "stop_type", nullable = false, length = 20)
    private String stopType;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "estimated_arrival")
    private Instant estimatedArrival;

    @Column(nullable = false)
    private boolean feasible = true;

    @Column(name = "infeasible_reason", length = 255)
    private String infeasibleReason;
}
