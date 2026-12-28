package com.beautyplatform.services.presentation.dto;

import com.beautyplatform.services.domain.ServiceCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateServiceRequest(
        @NotBlank String name,
        String description,
        @NotNull ServiceCategory category,
        @NotNull Long price,
        String currency,
        @NotNull Integer durationMinutes,
        String imageUrl
) {}
