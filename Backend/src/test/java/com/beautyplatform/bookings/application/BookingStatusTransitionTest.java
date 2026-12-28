package com.beautyplatform.bookings.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.bookings.domain.BookingStatus;
import com.beautyplatform.bookings.presentation.dto.BookingResponse;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingStatusTransitionTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private HaircareServiceRepository serviceRepository;
    @Mock private ProfessionalProfileRepository profileRepository;
    @Mock private com.beautyplatform.availabilities.application.AvailabilityService availabilityService;
    @Mock private com.beautyplatform.availabilities.domain.WeeklyScheduleRepository weeklyScheduleRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, serviceRepository, profileRepository, availabilityService, weeklyScheduleRepository);
    }

    private User createUser(long id, Role role) {
        User u = new User(); u.setId(id); u.setRole(role); return u;
    }

    private ProfessionalProfile createProfile(long profileId, long userId) {
        ProfessionalProfile p = new ProfessionalProfile(); p.setId(profileId); p.setUserId(userId); return p;
    }

    private Booking createBooking(BookingStatus status, long profId, long clientId) {
        Booking b = new Booking();
        b.setId(1L); b.setReference("ref-123");
        b.setProfessionalId(profId); b.setClientId(clientId);
        b.setStartAt(Instant.now().plus(1, ChronoUnit.DAYS));
        b.setEndAt(Instant.now().plus(1, ChronoUnit.DAYS).plus(1, ChronoUnit.HOURS));
        b.setTotalPrice(5000L); b.setCurrency("XAF"); b.setDurationMinutes(60);
        b.setServiceId(1L); b.setBookingStatus(status);
        return b;
    }

    @Test
    void confirm_throwsForbidden_whenClient() {
        User client = createUser(10L, Role.CLIENT);
        Booking booking = createBooking(BookingStatus.PENDING, 20L, 10L);

        when(bookingRepository.findByReference("ref-123")).thenReturn(Optional.of(booking));
        when(profileRepository.findByUserId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.confirmBooking(client, "ref-123"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("booking.access_denied"));
    }

    @Test
    void confirm_throwsBadRequest_whenAlreadyCompleted() {
        User professional = createUser(5L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(20L, 5L);
        Booking booking = createBooking(BookingStatus.COMPLETED, 20L, 10L);

        when(bookingRepository.findByReference("ref-123")).thenReturn(Optional.of(booking));
        when(profileRepository.findByUserId(5L)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> bookingService.confirmBooking(professional, "ref-123"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("booking.invalid_transition"));
    }

    @Test
    void cancelByClient_throwsBadRequest_whenCompleted() {
        User client = createUser(10L, Role.CLIENT);
        Booking booking = createBooking(BookingStatus.COMPLETED, 20L, 10L);

        when(bookingRepository.findByReference("ref-123")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelByClient(client, "ref-123", "Changed mind"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey()).isEqualTo("booking.invalid_transition"));
    }

    @Test
    void completeBooking_success_whenConfirmed() {
        User professional = createUser(5L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(20L, 5L);
        Booking booking = createBooking(BookingStatus.CONFIRMED, 20L, 10L);

        when(bookingRepository.findByReference("ref-123")).thenReturn(Optional.of(booking));
        when(profileRepository.findByUserId(5L)).thenReturn(Optional.of(profile));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse resp = bookingService.completeBooking(professional, "ref-123");

        assertThat(resp.bookingStatus()).isEqualTo("COMPLETED");
    }

    @Test
    void markNoShow_success_clientNoShow() {
        User professional = createUser(5L, Role.PROFESSIONAL);
        ProfessionalProfile profile = createProfile(20L, 5L);
        Booking booking = createBooking(BookingStatus.CONFIRMED, 20L, 10L);

        when(bookingRepository.findByReference("ref-123")).thenReturn(Optional.of(booking));
        when(profileRepository.findByUserId(5L)).thenReturn(Optional.of(profile));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse resp = bookingService.markNoShow(professional, "ref-123", true);

        assertThat(resp.bookingStatus()).isEqualTo("NO_SHOW_CLIENT");
    }
}
