package com.foodbridge.verification;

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
@Table(name = "verification_evidence")
public class VerificationEvidenceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pickup_id", nullable = false)
    private Long pickupId;

    @Column(name = "uploaded_by_user_id", nullable = false)
    private Long uploadedByUserId;

    @Column(name = "storage_key", nullable = false, unique = true, columnDefinition = "CHAR(36)")
    private String storageKey;

    @Column(name = "media_type", nullable = false, length = 100)
    private String mediaType;

    @Column(nullable = false, columnDefinition = "CHAR(64)")
    private String sha256;

    @Column(name = "original_size", nullable = false)
    private long originalSize;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
