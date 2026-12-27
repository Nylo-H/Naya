package com.beautyplatform.reviews.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.bookings.domain.BookingStatus;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.reviews.domain.Review;
import com.beautyplatform.reviews.domain.ReviewRepository;
import com.beautyplatform.reviews.presentation.dto.CreateReviewRequest;
import com.beautyplatform.reviews.presentation.dto.ReviewResponse;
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
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private BookingRepository bookingRepository;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, bookingRepository);
    }

    private User createClient(long id) {
        User u = new User(); u.setId(id); u.setRole(Role.CLIENT); return u;
    }

    private Booking createBooking(BookingStatus status, long clientId, long profId) {
        Booking b = new Booking();
        b.setId(1L); b.setReference("ref-001");
        b.setClientId(clientId); b.setProfessionalId(profId);
        b.setStartAt(Instant.now().minus(2, ChronoUnit.HOURS));
        b.setEndAt(Instant.now().minus(1, ChronoUnit.HOURS));
        b.setTotalPrice(5000L); b.setCurrency("XAF"); b.setDurationMinutes(60);
        b.setServiceId(1L); b.setBookingStatus(status);
        return b;
    }

    @Test
    void create_throwsBadRequest_whenBookingNotCompleted() {
        User client = createClient(10L);
        Booking booking = createBooking(BookingStatus.PENDING, 10L, 20L);
        CreateReviewRequest req = new CreateReviewRequest(1L, 5, "Super!");

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> reviewService.create(client, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey())
                        .isEqualTo("review.booking_not_completed"));
    }

    @Test
    void create_throwsConflict_whenDuplicateReview() {
        User client = createClient(10L);
        Booking booking = createBooking(BookingStatus.COMPLETED, 10L, 20L);
        CreateReviewRequest req = new CreateReviewRequest(1L, 5, "Super!");

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(1L)).thenReturn(true);

        assertThatThrownBy(() -> reviewService.create(client, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey())
                        .isEqualTo("review.already_exists"));
    }

    @Test
    void create_throwsForbidden_whenNotClient() {
        User otherClient = createClient(99L); // wrong client
        Booking booking = createBooking(BookingStatus.COMPLETED, 10L, 20L);
        CreateReviewRequest req = new CreateReviewRequest(1L, 5, "Super!");

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> reviewService.create(otherClient, req))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getMessageKey())
                        .isEqualTo("review.access_denied"));
    }

    @Test
    void create_success_forCompletedBooking() {
        User client = createClient(10L);
        Booking booking = createBooking(BookingStatus.COMPLETED, 10L, 20L);
        CreateReviewRequest req = new CreateReviewRequest(1L, 4, "Très bien!");

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(reviewRepository.existsByBookingId(1L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0); r.setId(1L); return r;
        });

        ReviewResponse resp = reviewService.create(client, req);

        assertThat(resp.rating()).isEqualTo(4);
        assertThat(resp.professionalId()).isEqualTo(20L);
    }
}
