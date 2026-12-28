package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.KycDecision;
import jakarta.validation.constraints.NotNull;

public record KycReviewRequest(
        @NotNull KycDecision decision,
        String reviewNote
) {}
