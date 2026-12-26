package com.beautyplatform.professionals.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record KycSubmissionRequest(
        @NotNull @Size(min = 3, max = 3) @Valid List<KycDocumentRequest> documents
) {}
