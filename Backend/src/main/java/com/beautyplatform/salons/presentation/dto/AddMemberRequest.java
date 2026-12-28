package com.beautyplatform.salons.presentation.dto;

import com.beautyplatform.salons.domain.SalonMemberRole;
import jakarta.validation.constraints.NotNull;

public record AddMemberRequest(
        @NotNull Long professionalProfileId,
        @NotNull SalonMemberRole role
) {}
