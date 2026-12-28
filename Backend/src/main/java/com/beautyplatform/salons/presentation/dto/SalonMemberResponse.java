package com.beautyplatform.salons.presentation.dto;

import com.beautyplatform.salons.domain.SalonMember;
import java.time.Instant;

public record SalonMemberResponse(
        Long id,
        Long salonId,
        Long professionalProfileId,
        String role,
        String status,
        Instant joinedAt
) {
    public static SalonMemberResponse from(SalonMember m) {
        return new SalonMemberResponse(
                m.getId(), m.getSalonId(), m.getProfessionalProfileId(),
                m.getRole().name(), m.getStatus().name(), m.getJoinedAt()
        );
    }
}
