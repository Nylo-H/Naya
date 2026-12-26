package com.beautyplatform.professionals.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfessionalProfileRequest(
        @NotBlank String displayName,
        String biography,
        String profilePhoto,
        @NotBlank String city,
        String neighborhood,
        Integer experienceYears
) {}
