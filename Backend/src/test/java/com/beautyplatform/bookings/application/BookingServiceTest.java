package com.beautyplatform.bookings.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.bookings.domain.BookingStatus;
import com.beautyplatform.bookings.presentation.dto.BookingResponse;
import com.beautyplatform.bookings.presentation.dto.CreateBookingRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.services.domain.HaircareService;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.services.domain.ServiceProviderType;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import com.beautyplatform.availabilities.application.AvailabilityService;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.anyInt;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private HaircareServiceRepository serviceRepository;
    @Mock private ProfessionalProfileRepository profileRepository;
    @Mock private AvailabilityService availabilityService;
    @Mock private com.beautyplatform.availabilities.domain.WeeklyScheduleRepository weeklyScheduleRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, serviceRepository, profileRepository, availabilityService, weeklyScheduleRepository);
    }

    private User createClient() {
        User u = new User(); u.setId(10L); u.setRole(Role.CLIENT); return u;
    }

    private HaircareService createService(Long profileId) {
        HaircareService s = new HaircareService();
        s.setId(1L); s.setName("Tresses"); s.setPrice(5000L); s.setCurrency("XAF");
        s.setDurationMinutes(60); s.setProviderType(ServiceProviderType.PROFESSIONAL);
        s.setProviderId(profileId); s.setActive(true);
        return s;
    }

    @Test
    void create_savesBooking_withPriceSnapshot() {
        User client = createClient();
        HaircareService service = createService(20L);
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(20L);

        Instant startAt = Instant.now().plus(1, ChronoUnit.DAYS);
        CreateBookingRequest req = new CreateBookingRequest(1L, startAt, null);

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(service));
        when(profileRepository.findById(20L)).thenReturn(Optional.of(profile));
        // No schedule (weeklyScheduleRepository returns empty by default) = no availability check
        when(bookingRepository.findConflictingBookings(any(), any(), any())).thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0); b.setId(1L); return b;
        });

        BookingResponse resp = bookingService.create(client, req);

        assertThat(resp.totalPrice()).isEqualTo(5000L);
        assertThat(resp.durationMinutes()).isEqualTo(60);
        assertThat(resp.bookingStatus()).isEqualTo("PENDING");
    }

    @Test
    void create_throwsBadRequest_whenStartInPast() {
        User client = createClient();
        HaircareService service = createService(20L);

        Instant pastStart = Instant.now().minus(1, ChronoUnit.HOURS);
        CreateBookingRequest req = new CreateBookingRequest(1L, pastStart, null);

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(service));

        assertThatThrownBy(() -> bookingService.create(client, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("booking.start_in_past"));
    }

    @Test
    void create_throwsConflict_whenOverlap() {
        User client = createClient();
        HaircareService service = createService(20L);
        ProfessionalProfile profile = new ProfessionalProfile();
        profile.setId(20L);

        Instant startAt = Instant.now().plus(1, ChronoUnit.DAYS);
        CreateBookingRequest req = new CreateBookingRequest(1L, startAt, null);

        Booking existing = new Booking(); existing.setId(99L);

        when(serviceRepository.findById(1L)).thenReturn(Optional.of(service));
        when(profileRepository.findById(20L)).thenReturn(Optional.of(profile));
        // weeklyScheduleRepository returns empty Optional by default → no availability check
        when(bookingRepository.findConflictingBookings(any(), any(), any())).thenReturn(java.util.List.of(existing));

        assertThatThrownBy(() -> bookingService.create(client, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("booking.conflict"));
    }
}
