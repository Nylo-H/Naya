package com.beautyplatform.availabilities.presentation.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilityExceptionRequest(
        @NotNull LocalDate date,
        @NotNull Boolean isAvailable,
        LocalTime startTime,
        LocalTime endTime,
        String reason
) {}
