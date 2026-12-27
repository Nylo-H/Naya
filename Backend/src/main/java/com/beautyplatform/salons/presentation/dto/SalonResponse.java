package com.beautyplatform.salons.presentation.dto;

import com.beautyplatform.salons.domain.Salon;
import java.time.Instant;

public record SalonResponse(
        Long id,
        Long ownerId,
        String name,
        String description,
        String logo,
        String city,
        String neighborhood,
        String address,
        String phoneNumber,
        String verificationStatus,
        boolean active,
        Instant createdAt
) {
    public static SalonResponse from(Salon salon) {
        return new SalonResponse(
                salon.getId(), salon.getOwnerId(), salon.getName(),
                salon.getDescription(), salon.getLogo(), salon.getCity(),
                salon.getNeighborhood(), salon.getAddress(), salon.getPhoneNumber(),
                salon.getVerificationStatus().name(), salon.isActive(), salon.getCreatedAt()
        );
    }
}
