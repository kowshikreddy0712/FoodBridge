package com.foodbridge.event;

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

import com.foodbridge.listing.ListingUnit;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "events")
public class EventEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donor_org_id", nullable = false)
    private Long donorOrgId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "event_name", nullable = false, length = 200)
    private String eventName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventCategory category;

    @Column(name = "venue_name", nullable = false, length = 200)
    private String venueName;

    @Column(name = "area_name", length = 100)
    private String areaName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "expected_guests", nullable = false)
    private int expectedGuests;

    @Column(name = "updated_attendance")
    private Integer updatedAttendance;

    @Column(name = "prepared_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal preparedQty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingUnit unit;

    @Column(name = "estimated_surplus_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal estimatedSurplusQty;

    @Column(name = "confirmed_surplus_qty", precision = 12, scale = 3)
    private BigDecimal confirmedSurplusQty;

    @Column(name = "expected_surplus_time", nullable = false)
    private Instant expectedSurplusTime;

    @Column(name = "food_categories", nullable = false, length = 255)
    private String foodCategories;

    @Column(name = "storage_facilities", length = 255)
    private String storageFacilities;

    @Column(name = "contact_info", length = 255)
    private String contactInfo;

    @Column(name = "contact_disclosure_authorized", nullable = false)
    private boolean contactDisclosureAuthorized = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventStatus status = EventStatus.UPCOMING;

    @Column(name = "linked_listing_id")
    private Long linkedListingId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
