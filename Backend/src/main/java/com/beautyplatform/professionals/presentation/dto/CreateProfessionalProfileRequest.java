package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.ProfessionalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateProfessionalProfileRequest(
        @NotBlank String displayName,
        String biography,
        String profilePhoto,
        @NotBlank String city,
        String neighborhood,
        @NotNull ProfessionalStatus professionalStatus,
        Integer experienceYears
) {}
