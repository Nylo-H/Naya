package com.beautyplatform.salons.presentation.dto;

import com.beautyplatform.salons.domain.SalonMemberRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(
        @NotNull SalonMemberRole role
) {}
