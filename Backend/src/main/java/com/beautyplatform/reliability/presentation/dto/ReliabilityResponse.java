package com.beautyplatform.reliability.presentation.dto;

import java.math.BigDecimal;

public record ReliabilityResponse(
        Long professionalId,
        BigDecimal score,
        String profileStatus,
        int completedBookingsCount,
        int verifiedReviewsCount
) {}
