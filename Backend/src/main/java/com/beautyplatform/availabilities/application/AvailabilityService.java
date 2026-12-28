package com.beautyplatform.availabilities.application;

import com.beautyplatform.availabilities.domain.AvailabilityException;
import com.beautyplatform.availabilities.domain.AvailabilityExceptionRepository;
import com.beautyplatform.availabilities.domain.DayOfWeekSlot;
import com.beautyplatform.availabilities.domain.DayOfWeekSlotRepository;
import com.beautyplatform.availabilities.domain.WeeklySchedule;
import com.beautyplatform.availabilities.domain.WeeklyScheduleRepository;
import com.beautyplatform.availabilities.presentation.dto.AvailabilityExceptionRequest;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import com.beautyplatform.availabilities.presentation.dto.WeeklyScheduleRequest;
import com.beautyplatform.availabilities.presentation.dto.WeeklyScheduleResponse;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.salons.domain.SalonRepository;
import com.beautyplatform.users.domain.User;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AvailabilityService {

    private final WeeklyScheduleRepository scheduleRepository;
    private final DayOfWeekSlotRepository slotRepository;
    private final AvailabilityExceptionRepository exceptionRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final SalonRepository salonRepository;
    private final SlotCalculator slotCalculator;

    public AvailabilityService(WeeklyScheduleRepository scheduleRepository,
                                DayOfWeekSlotRepository slotRepository,
                                AvailabilityExceptionRepository exceptionRepository,
                                ProfessionalProfileRepository profileRepository,
                                SalonRepository salonRepository,
                                SlotCalculator slotCalculator) {
        this.scheduleRepository = scheduleRepository;
        this.slotRepository = slotRepository;
        this.exceptionRepository = exceptionRepository;
        this.profileRepository = profileRepository;
        this.salonRepository = salonRepository;
        this.slotCalculator = slotCalculator;
    }

    public WeeklyScheduleResponse setSchedule(User user, String providerType, Long providerId,
                                               WeeklyScheduleRequest request) {
        checkOwnership(user, providerType, providerId);

        // Deactivate existing schedule
        scheduleRepository.findByProviderTypeAndProviderIdAndActiveTrue(providerType, providerId)
                .ifPresent(s -> {
                    slotRepository.deleteByWeeklyScheduleId(s.getId());
                    s.setActive(false);
                    scheduleRepository.save(s);
                });

        WeeklySchedule schedule = new WeeklySchedule();
        schedule.setProviderType(providerType);
        schedule.setProviderId(providerId);
        schedule = scheduleRepository.save(schedule);

        final Long scheduleId = schedule.getId();
        List<DayOfWeekSlot> slots = request.slots().stream().map(req -> {
            DayOfWeekSlot slot = new DayOfWeekSlot();
            slot.setWeeklyScheduleId(scheduleId);
            slot.setDayOfWeek(req.dayOfWeek());
            slot.setStartTime(req.startTime());
            slot.setEndTime(req.endTime());
            return slot;
        }).toList();
        slotRepository.saveAll(slots);

        return WeeklyScheduleResponse.from(schedule, slots);
    }

    @Transactional(readOnly = true)
    public WeeklyScheduleResponse getSchedule(String providerType, Long providerId) {
        WeeklySchedule schedule = scheduleRepository
                .findByProviderTypeAndProviderIdAndActiveTrue(providerType, providerId)
                .orElseThrow(() -> new ResourceNotFoundException("WeeklySchedule", "providerId", providerId));
        List<DayOfWeekSlot> slots = slotRepository.findByWeeklyScheduleId(schedule.getId());
        return WeeklyScheduleResponse.from(schedule, slots);
    }

    public AvailabilityException addException(User user, String providerType, Long providerId,
                                               AvailabilityExceptionRequest request) {
        checkOwnership(user, providerType, providerId);
        AvailabilityException ex = new AvailabilityException();
        ex.setProviderType(providerType);
        ex.setProviderId(providerId);
        ex.setDate(request.date());
        ex.setAvailable(request.isAvailable());
        ex.setStartTime(request.startTime());
        ex.setEndTime(request.endTime());
        ex.setReason(request.reason());
        return exceptionRepository.save(ex);
    }

    @Transactional(readOnly = true)
    public List<AvailableSlotResponse> getAvailableSlots(String providerType, Long providerId,
                                                          LocalDate date, int durationMinutes) {
        WeeklySchedule schedule = scheduleRepository
                .findByProviderTypeAndProviderIdAndActiveTrue(providerType, providerId)
                .orElse(new WeeklySchedule());
        List<DayOfWeekSlot> slots = schedule.getId() != null
                ? slotRepository.findByWeeklyScheduleId(schedule.getId())
                : Collections.emptyList();
        List<AvailabilityException> exceptions = exceptionRepository
                .findByProviderTypeAndProviderIdAndDate(providerType, providerId, date);

        return slotCalculator.calculate(providerId, providerType, date, durationMinutes,
                Collections.emptyList(), schedule, slots, exceptions);
    }

    private void checkOwnership(User user, String providerType, Long providerId) {
        if ("PROFESSIONAL".equals(providerType)) {
            profileRepository.findByUserId(user.getId())
                    .filter(p -> p.getId().equals(providerId))
                    .orElseThrow(() -> new BusinessException("auth.not_service_owner", ErrorCode.FORBIDDEN));
        } else if ("SALON".equals(providerType)) {
            salonRepository.findById(providerId)
                    .filter(s -> s.getOwnerId().equals(user.getId()))
                    .orElseThrow(() -> new BusinessException("auth.not_salon_owner", ErrorCode.FORBIDDEN));
        }
    }
}
