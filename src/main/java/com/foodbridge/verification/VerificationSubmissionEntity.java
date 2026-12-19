package com.foodbridge.verification;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "verification_submissions")
public class VerificationSubmissionEntity {
    @EmbeddedId
    private VerificationSubmissionId id;

    @Column(name = "confirmed_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal confirmedQty;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
}
