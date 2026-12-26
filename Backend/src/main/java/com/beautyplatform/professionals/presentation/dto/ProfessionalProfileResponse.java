package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.ProfessionalProfile;
import java.math.BigDecimal;
import java.time.Instant;

public record ProfessionalProfileResponse(
        Long id,
        Long userId,
        String displayName,
        String biography,
        String profilePhoto,
        String city,
        String neighborhood,
        String professionalStatus,
        String verificationStatus,
        Integer experienceYears,
        BigDecimal reliabilityScore,
        Integer completedBookingsCount,
        Instant createdAt
) {
    public static ProfessionalProfileResponse from(ProfessionalProfile profile) {
        return new ProfessionalProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getDisplayName(),
                profile.getBiography(),
                profile.getProfilePhoto(),
                profile.getCity(),
                profile.getNeighborhood(),
                profile.getProfessionalStatus().name(),
                profile.getVerificationStatus().name(),
                profile.getExperienceYears(),
                profile.getReliabilityScore(),
                profile.getCompletedBookingsCount(),
                profile.getCreatedAt()
        );
    }
}
