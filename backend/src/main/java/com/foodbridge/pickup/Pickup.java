package com.foodbridge.pickup;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.foodbridge.common.exception.ApiException;

@Entity
@Table(name = "pickups")
public class Pickup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_id", nullable = false, unique = true)
    private Long reservationId;

    @Column(name = "volunteer_id")
    private Long volunteerId;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "collected_at")
    private Instant collectedAt;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Pickup() {}

    public Pickup(Long reservationId, Long volunteerId, Instant scheduledAt, String status, Instant now) {
        this.reservationId = reservationId;
        this.volunteerId = volunteerId;
        this.scheduledAt = scheduledAt;
        this.status = status;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void assign(Long volunteerId, Instant now) {
        this.volunteerId = volunteerId;
        this.status = "CONFIRMED";
        this.updatedAt = now;
    }

    public void startTransit(Instant now) {
        if (!"CONFIRMED".equals(status)) {
            throw ApiException.conflict("INVALID_PICKUP_STATE", "Only confirmed pickups can start transit");
        }
        this.status = "IN_TRANSIT";
        this.updatedAt = now;
    }

    public void markCollected(Instant now) {
        if (!"IN_TRANSIT".equals(status) && !"CONFIRMED".equals(status)) {
            throw ApiException.conflict("INVALID_PICKUP_STATE", "Pickup must be confirmed before collection");
        }
        this.status = "COLLECTED";
        this.collectedAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getReservationId() { return reservationId; }
    public Long getVolunteerId() { return volunteerId; }
    public Instant getScheduledAt() { return scheduledAt; }
    public Instant getCollectedAt() { return collectedAt; }
    public String getStatus() { return status; }
}
