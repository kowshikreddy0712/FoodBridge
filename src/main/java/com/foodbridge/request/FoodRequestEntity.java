package com.foodbridge.request;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.foodbridge.listing.ListingUnit;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "food_requests")
public class FoodRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_org_id", nullable = false)
    private Long recipientOrgId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "target_donor_org_id")
    private Long targetDonorOrgId;

    @Column(name = "area_id")
    private Long areaId;

    @Column(name = "area_name", length = 100)
    private String areaName;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "food_category", nullable = false, length = 80)
    private String foodCategory;

    @Column(name = "required_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal requiredQty;

    @Column(name = "fulfilled_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal fulfilledQty = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingUnit unit;

    @Column(name = "people_count")
    private Integer peopleCount;

    @Column(name = "needed_by", nullable = false)
    private Instant neededBy;

    @Column(name = "dietary_notes", length = 500)
    private String dietaryNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestUrgency urgency = RequestUrgency.MEDIUM;

    @Column(name = "cross_region_enabled", nullable = false)
    private boolean crossRegionEnabled = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FoodRequestStatus status = FoodRequestStatus.OPEN;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public BigDecimal getRemainingQty() {
        return requiredQty.subtract(fulfilledQty).max(BigDecimal.ZERO);
    }
}
