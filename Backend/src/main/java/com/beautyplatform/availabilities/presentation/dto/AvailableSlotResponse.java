package com.beautyplatform.availabilities.presentation.dto;

import java.time.Instant;

public record AvailableSlotResponse(Instant startAt, Instant endAt) {}
