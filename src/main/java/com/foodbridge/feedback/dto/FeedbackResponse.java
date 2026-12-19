package com.foodbridge.feedback.dto;

import java.time.Instant;

public record FeedbackResponse(
    Long id,
    Long organizationId,
    String ngoName,
    Integer rating,
    String feedback,
    boolean publicConsent,
    Instant createdAt,
    Instant updatedAt
) {
}
