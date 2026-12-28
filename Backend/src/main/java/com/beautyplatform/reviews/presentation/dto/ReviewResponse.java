package com.beautyplatform.reviews.presentation.dto;

import com.beautyplatform.reviews.domain.Review;
import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long bookingId,
        Long professionalId,
        int rating,
        String comment,
        String status,
        Instant createdAt
) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(r.getId(), r.getBookingId(), r.getProfessionalId(),
                r.getRating(), r.getComment(), r.getStatus().name(), r.getCreatedAt());
    }
}
