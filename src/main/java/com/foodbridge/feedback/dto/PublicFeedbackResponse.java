package com.foodbridge.feedback.dto;

import java.time.Instant;

public record PublicFeedbackResponse(
    Long id,
    String ngoName,
    Integer rating,
    String feedback,
    Instant createdAt
) {
}
