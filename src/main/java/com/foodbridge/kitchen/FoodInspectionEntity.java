package com.foodbridge.kitchen;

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
@Table(name = "food_inspections")
public class FoodInspectionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false)
    private Long batchId;

    @Column(name = "inspector_user_id", nullable = false)
    private Long inspectorUserId;

    @Column(nullable = false, length = 30)
    private String outcome;

    @Column(name = "accepted_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal acceptedQty;

    @Column(name = "rejected_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal rejectedQty = BigDecimal.ZERO;

    @Column(name = "temperature_c", precision = 5, scale = 2)
    private BigDecimal temperatureC;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(length = 500)
    private String notes;

    @Column(name = "inspected_at", nullable = false)
    private Instant inspectedAt;
}
