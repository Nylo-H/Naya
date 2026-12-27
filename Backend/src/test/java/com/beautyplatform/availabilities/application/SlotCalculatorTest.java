package com.beautyplatform.availabilities.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.beautyplatform.availabilities.domain.AvailabilityException;
import com.beautyplatform.availabilities.domain.DayOfWeekSlot;
import com.beautyplatform.availabilities.domain.WeeklySchedule;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SlotCalculatorTest {

    private SlotCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SlotCalculator();
    }

    // Monday 2026-12-28
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);

    private DayOfWeekSlot mondaySlot(LocalTime start, LocalTime end) {
        DayOfWeekSlot slot = new DayOfWeekSlot();
        slot.setDayOfWeek(DayOfWeek.MONDAY);
        slot.setStartTime(start);
        slot.setEndTime(end);
        return slot;
    }

    @Test
    void calculate_returnsSlots_forWorkingDay() {
        WeeklySchedule schedule = new WeeklySchedule();
        DayOfWeekSlot slot = mondaySlot(LocalTime.of(9, 0), LocalTime.of(17, 0));
        List<AvailableSlotResponse> slots = calculator.calculate(
                1L, "PROFESSIONAL", MONDAY, 60,
                Collections.emptyList(), schedule, List.of(slot), Collections.emptyList());

        assertThat(slots).isNotEmpty();
        assertThat(slots).hasSize(8); // 9h-17h = 8 créneaux d'une heure
    }

    @Test
    void calculate_excludesBookedSlots() {
        WeeklySchedule schedule = new WeeklySchedule();
        DayOfWeekSlot slot = mondaySlot(LocalTime.of(9, 0), LocalTime.of(17, 0));

        // Booked 10:00-11:00
        Instant bookedStart = MONDAY.atTime(10, 0).toInstant(ZoneOffset.UTC);
        Instant bookedEnd = MONDAY.atTime(11, 0).toInstant(ZoneOffset.UTC);
        // Simulate an existing booking as a simple time range
        List<Instant[]> bookedRanges = new java.util.ArrayList<>();
        bookedRanges.add(new Instant[]{bookedStart, bookedEnd});

        List<AvailableSlotResponse> slots = calculator.calculateWithRanges(
                1L, "PROFESSIONAL", MONDAY, 60,
                bookedRanges, schedule, List.of(slot), Collections.emptyList());

        assertThat(slots).hasSize(7); // 8 - 1 booked = 7
        boolean hasBookedSlot = slots.stream()
                .anyMatch(s -> s.startAt().equals(bookedStart));
        assertThat(hasBookedSlot).isFalse();
    }

    @Test
    void calculate_returnsEmpty_forExceptionClosed() {
        WeeklySchedule schedule = new WeeklySchedule();
        DayOfWeekSlot slot = mondaySlot(LocalTime.of(9, 0), LocalTime.of(17, 0));

        AvailabilityException exception = new AvailabilityException();
        exception.setDate(MONDAY);
        exception.setAvailable(false);

        List<AvailableSlotResponse> slots = calculator.calculate(
                1L, "PROFESSIONAL", MONDAY, 60,
                Collections.emptyList(), schedule, List.of(slot), List.of(exception));

        assertThat(slots).isEmpty();
    }

    @Test
    void calculate_returnsEmpty_forNonWorkingDay() {
        WeeklySchedule schedule = new WeeklySchedule();
        // No slots for Monday
        List<AvailableSlotResponse> slots = calculator.calculate(
                1L, "PROFESSIONAL", MONDAY, 60,
                Collections.emptyList(), schedule, Collections.emptyList(), Collections.emptyList());

        assertThat(slots).isEmpty();
    }
}
