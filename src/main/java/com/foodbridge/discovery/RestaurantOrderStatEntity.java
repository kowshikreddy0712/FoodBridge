package com.foodbridge.discovery;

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
@Table(name = "restaurant_order_stats")
public class RestaurantOrderStatEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donor_org_id", nullable = false)
    private Long donorOrgId;

    @Column(nullable = false, columnDefinition = "TINYINT")
    private int weekday;

    @Column(name = "time_slot", nullable = false, length = 40)
    private String timeSlot;

    @Column(name = "expected_orders", nullable = false, precision = 10, scale = 2)
    private BigDecimal expectedOrders;

    @Column(name = "actual_orders", nullable = false, precision = 10, scale = 2)
    private BigDecimal actualOrders;

    @Column(name = "observation_count", nullable = false)
    private int observationCount = 0;

    @Column(name = "closing_time", nullable = false)
    private LocalTime closingTime;

    @Column(name = "simulated_demo", nullable = false)
    private boolean simulatedDemo = true;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;
}
