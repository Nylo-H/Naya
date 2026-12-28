package com.beautyplatform.availabilities.presentation.dto;

import com.beautyplatform.availabilities.domain.DayOfWeekSlot;
import com.beautyplatform.availabilities.domain.WeeklySchedule;
import java.util.List;

public record WeeklyScheduleResponse(
        Long id,
        String providerType,
        Long providerId,
        boolean active,
        List<DaySlotResponse> slots
) {
    public record DaySlotResponse(String dayOfWeek, String startTime, String endTime) {
        public static DaySlotResponse from(DayOfWeekSlot s) {
            return new DaySlotResponse(s.getDayOfWeek().name(), s.getStartTime().toString(), s.getEndTime().toString());
        }
    }

    public static WeeklyScheduleResponse from(WeeklySchedule schedule, List<DayOfWeekSlot> slots) {
        return new WeeklyScheduleResponse(
                schedule.getId(), schedule.getProviderType(), schedule.getProviderId(),
                schedule.isActive(), slots.stream().map(DaySlotResponse::from).toList());
    }
}
