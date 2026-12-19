package com.foodbridge.verification;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class VerificationSubmissionId implements Serializable {
    @Column(name = "pickup_id", nullable = false)
    private Long pickupId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VerificationParty party;
}
