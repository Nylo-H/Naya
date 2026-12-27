package com.beautyplatform.availabilities.application;

import com.beautyplatform.availabilities.domain.AvailabilityException;
import com.beautyplatform.availabilities.domain.DayOfWeekSlot;
import com.beautyplatform.availabilities.domain.WeeklySchedule;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SlotCalculator {

    public List<AvailableSlotResponse> calculate(
            Long providerId, String providerType, LocalDate date, int slotDurationMinutes,
            List<Instant> bookedStartTimes, WeeklySchedule schedule, List<DayOfWeekSlot> slots,
            List<AvailabilityException> exceptions) {

        List<Instant[]> ranges = bookedStartTimes.stream()
                .map(start -> new Instant[]{start, start.plusSeconds(slotDurationMinutes * 60L)})
                .toList();
        return calculateWithRanges(providerId, providerType, date, slotDurationMinutes, ranges, schedule, slots, exceptions);
    }

    public List<AvailableSlotResponse> calculateWithRanges(
            Long providerId, String providerType, LocalDate date, int slotDurationMinutes,
            List<Instant[]> bookedRanges, WeeklySchedule schedule, List<DayOfWeekSlot> slots,
            List<AvailabilityException> exceptions) {

        // Check for closing exception
        for (AvailabilityException ex : exceptions) {
            if (ex.getDate().equals(date) && !ex.isAvailable()) {
                return List.of();
            }
        }

        // Find day-of-week slot
        DayOfWeekSlot daySlot = slots.stream()
                .filter(s -> s.getDayOfWeek() == date.getDayOfWeek())
                .findFirst().orElse(null);

        // Check for opening exception override
        AvailabilityException openException = exceptions.stream()
                .filter(ex -> ex.getDate().equals(date) && ex.isAvailable())
                .findFirst().orElse(null);

        LocalTime workStart;
        LocalTime workEnd;

        if (openException != null && openException.getStartTime() != null) {
            workStart = openException.getStartTime();
            workEnd = openException.getEndTime();
        } else if (daySlot != null) {
            workStart = daySlot.getStartTime();
            workEnd = daySlot.getEndTime();
        } else {
            return List.of();
        }

        List<AvailableSlotResponse> available = new ArrayList<>();
        LocalTime cursor = workStart;

        while (!cursor.plusMinutes(slotDurationMinutes).isAfter(workEnd)) {
            Instant slotStart = date.atTime(cursor).toInstant(ZoneOffset.UTC);
            Instant slotEnd = slotStart.plusSeconds(slotDurationMinutes * 60L);

            boolean overlaps = bookedRanges.stream()
                    .anyMatch(r -> slotStart.isBefore(r[1]) && slotEnd.isAfter(r[0]));

            if (!overlaps) {
                available.add(new AvailableSlotResponse(slotStart, slotEnd));
            }
            cursor = cursor.plusMinutes(slotDurationMinutes);
        }

        return available;
    }
}
