package com.beautyplatform.bookings.presentation.dto;

import jakarta.validation.constraints.NotNull;

public record NoShowRequest(@NotNull Boolean clientNoShow) {}
