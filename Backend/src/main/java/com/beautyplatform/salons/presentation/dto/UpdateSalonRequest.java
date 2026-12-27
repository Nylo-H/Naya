package com.beautyplatform.salons.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateSalonRequest(
        @NotBlank String name,
        String description,
        String logo,
        @NotBlank String city,
        String neighborhood,
        String address,
        String phoneNumber
) {}
