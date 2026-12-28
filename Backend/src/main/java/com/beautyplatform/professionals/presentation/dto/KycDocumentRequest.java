package com.beautyplatform.professionals.presentation.dto;

import com.beautyplatform.professionals.domain.KycDocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record KycDocumentRequest(
        @NotNull KycDocumentType documentType,
        @NotBlank String documentUrl,
        @NotBlank String originalFileName
) {}
