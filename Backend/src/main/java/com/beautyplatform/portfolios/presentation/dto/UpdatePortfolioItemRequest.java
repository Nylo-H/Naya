package com.beautyplatform.portfolios.presentation.dto;

import com.beautyplatform.services.domain.ServiceCategory;
import jakarta.validation.constraints.NotBlank;

public record UpdatePortfolioItemRequest(
        @NotBlank String title,
        String description,
        @NotBlank String imageUrl,
        ServiceCategory category
) {}
