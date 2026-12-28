package com.beautyplatform.services.presentation.dto;

import com.beautyplatform.services.domain.HaircareService;
import java.time.Instant;

public record ServiceResponse(
        Long id,
        String name,
        String description,
        String category,
        Long price,
        String currency,
        Integer durationMinutes,
        String imageUrl,
        String providerType,
        Long providerId,
        boolean active,
        Instant createdAt
) {
    public static ServiceResponse from(HaircareService s) {
        return new ServiceResponse(s.getId(), s.getName(), s.getDescription(),
                s.getCategory().name(), s.getPrice(), s.getCurrency(),
                s.getDurationMinutes(), s.getImageUrl(),
                s.getProviderType().name(), s.getProviderId(), s.isActive(), s.getCreatedAt());
    }
}
