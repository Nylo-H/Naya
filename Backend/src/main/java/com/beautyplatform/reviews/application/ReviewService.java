package com.beautyplatform.reviews.application;

import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.bookings.domain.BookingStatus;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.reliability.application.ReliabilityService;
import com.beautyplatform.reliability.domain.ReliabilityEventType;
import com.beautyplatform.reviews.domain.Review;
import com.beautyplatform.reviews.domain.ReviewRepository;
import com.beautyplatform.reviews.domain.ReviewStatus;
import com.beautyplatform.reviews.presentation.dto.CreateReviewRequest;
import com.beautyplatform.reviews.presentation.dto.ReviewResponse;
import com.beautyplatform.users.domain.User;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ReliabilityService reliabilityService;

    public ReviewService(ReviewRepository reviewRepository, BookingRepository bookingRepository) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
    }

    public ReviewResponse create(User client, CreateReviewRequest request) {
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", request.bookingId()));

        if (!booking.getClientId().equals(client.getId())) {
            throw new BusinessException("review.access_denied", ErrorCode.FORBIDDEN);
        }
        if (booking.getBookingStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException("review.booking_not_completed", ErrorCode.BAD_REQUEST);
        }
        if (reviewRepository.existsByBookingId(request.bookingId())) {
            throw new BusinessException("review.already_exists", ErrorCode.CONFLICT);
        }

        Review review = new Review();
        review.setBookingId(request.bookingId());
        review.setClientId(client.getId());
        review.setProfessionalId(booking.getProfessionalId());
        review.setRating(request.rating());
        review.setComment(request.comment());
        ReviewResponse response = ReviewResponse.from(reviewRepository.save(review));
        if (reliabilityService != null) {
            BigDecimal impact = BigDecimal.valueOf((request.rating() - 3) * 0.2);
            reliabilityService.recordEvent(booking.getProfessionalId(),
                    ReliabilityEventType.CUSTOMER_REVIEW, response.id().toString(), impact, null);
        }
        return response;
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> listByProfessional(Long professionalId, Pageable pageable) {
        return reviewRepository.findByProfessionalIdAndStatus(professionalId, ReviewStatus.PUBLISHED, pageable)
                .map(ReviewResponse::from);
    }

    @Transactional(readOnly = true)
    public Double getAverageRating(Long professionalId) {
        return reviewRepository.calculateAverageRating(professionalId);
    }
}
