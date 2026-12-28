package com.beautyplatform.availabilities.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record WeeklyScheduleRequest(
        @NotNull @Valid List<DayOfWeekSlotRequest> slots
) {}
