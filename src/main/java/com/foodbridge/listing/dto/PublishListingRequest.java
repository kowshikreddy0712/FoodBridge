package com.foodbridge.listing.dto;

import jakarta.validation.constraints.AssertTrue;

public record PublishListingRequest(
    @AssertTrue(message = "Donor safety attestation must be accepted before publishing")
    boolean attestationAccepted
) {
}
