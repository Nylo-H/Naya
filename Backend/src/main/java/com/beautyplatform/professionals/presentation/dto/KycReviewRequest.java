package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.KycSubmissionStatus;
import jakarta.validation.constraints.NotNull;

public record KycReviewRequest(
        @NotNull KycSubmissionStatus decision,
        String reviewNote
) {}
