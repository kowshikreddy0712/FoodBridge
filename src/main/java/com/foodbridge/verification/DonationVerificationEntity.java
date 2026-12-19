package com.foodbridge.verification;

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

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "donation_verifications")
public class DonationVerificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pickup_id", nullable = false, unique = true)
    private Long pickupId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private VerificationPartyStatus verificationStatus;

    @Column(name = "donor_confirmed_qty", precision = 12, scale = 3)
    private BigDecimal donorConfirmedQty;

    @Column(name = "recipient_confirmed_qty", precision = 12, scale = 3)
    private BigDecimal recipientConfirmedQty;

    @Column(name = "confirmed_code_hash", columnDefinition = "CHAR(64)")
    private String confirmedCodeHash;

    @Column(name = "verification_attempts", nullable = false)
    private int verificationAttempts = 0;

    @Column(name = "discrepancy_note", columnDefinition = "TEXT")
    private String discrepancyNote;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
