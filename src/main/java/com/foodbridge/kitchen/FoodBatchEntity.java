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
@Table(name = "food_batches")
public class FoodBatchEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", nullable = false, unique = true, length = 40)
    private String batchCode;

    @Column(name = "passport_ref", unique = true, columnDefinition = "CHAR(36)")
    private String passportRef;

    @Column(name = "source_listing_id")
    private Long sourceListingId;

    @Column(name = "source_reservation_id")
    private Long sourceReservationId;

    @Column(name = "parent_batch_id")
    private Long parentBatchId;

    @Column(name = "kitchen_org_id", nullable = false)
    private Long kitchenOrgId;

    @Column(name = "recipient_ngo_org_id")
    private Long recipientNgoOrgId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "food_category", nullable = false, length = 80)
    private String foodCategory;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "remaining_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal remainingQty;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "prepared_at", nullable = false)
    private Instant preparedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "safe_consumption_deadline", nullable = false)
    private Instant safeConsumptionDeadline;

    @Column(name = "storage_method", nullable = false, length = 40)
    private String storageMethod;

    @Column(nullable = false, length = 30)
    private String status = "RECEIVED";

    @Column(name = "is_intermediate_transfer", nullable = false)
    private boolean intermediateTransfer = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
