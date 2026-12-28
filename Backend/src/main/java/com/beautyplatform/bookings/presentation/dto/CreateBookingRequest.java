package com.beautyplatform.bookings.presentation.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record CreateBookingRequest(
        @NotNull Long serviceId,
        @NotNull Instant startAt,
        String clientNote
) {}
