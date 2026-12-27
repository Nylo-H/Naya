package com.beautyplatform.portfolios.presentation.dto;

import com.beautyplatform.portfolios.domain.PortfolioItem;
import java.time.Instant;

public record PortfolioItemResponse(
        Long id,
        Long professionalProfileId,
        String title,
        String description,
        String imageUrl,
        String category,
        Instant createdAt
) {
    public static PortfolioItemResponse from(PortfolioItem item) {
        return new PortfolioItemResponse(
                item.getId(), item.getProfessionalProfileId(),
                item.getTitle(), item.getDescription(), item.getImageUrl(),
                item.getCategory() != null ? item.getCategory().name() : null,
                item.getCreatedAt()
        );
    }
}
