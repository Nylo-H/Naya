package com.beautyplatform.administration.application;

import com.beautyplatform.administration.domain.AuditLog;
import com.beautyplatform.administration.domain.AuditLogRepository;
import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.professionals.domain.VerificationStatus;
import com.beautyplatform.reviews.domain.Review;
import com.beautyplatform.reviews.domain.ReviewRepository;
import com.beautyplatform.reviews.domain.ReviewStatus;
import com.beautyplatform.salons.domain.Salon;
import com.beautyplatform.salons.domain.SalonRepository;
import com.beautyplatform.users.domain.Role;
import com.beautyplatform.users.domain.User;
import com.beautyplatform.users.domain.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final SalonRepository salonRepository;
    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final AuditLogRepository auditLogRepository;

    public AdminService(UserRepository userRepository, ProfessionalProfileRepository profileRepository,
                        SalonRepository salonRepository, ReviewRepository reviewRepository,
                        BookingRepository bookingRepository, AuditLogRepository auditLogRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.salonRepository = salonRepository;
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public Page<User> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public void suspendUser(User admin, Long userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        if (target.getRole() == Role.ADMIN || target.getRole() == Role.SUPER_ADMIN) {
            throw new BusinessException("admin.cannot_suspend_admin", ErrorCode.BAD_REQUEST);
        }
        target.setActive(false);
        userRepository.save(target);
        audit(admin, "SUSPEND_USER", "User", userId, "Suspended user " + target.getEmail());
    }

    public void reactivateUser(User admin, Long userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        target.setActive(true);
        userRepository.save(target);
        audit(admin, "REACTIVATE_USER", "User", userId, "Reactivated user " + target.getEmail());
    }

    public void verifyProfessional(User admin, Long profileId, VerificationStatus status, String reason) {
        ProfessionalProfile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", profileId));
        profile.setVerificationStatus(status);
        profileRepository.save(profile);
        audit(admin, "VERIFY_PROFESSIONAL", "ProfessionalProfile", profileId,
                status.name() + (reason != null ? ": " + reason : ""));
    }

    public void verifySalon(User admin, Long salonId, VerificationStatus status) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", "id", salonId));
        salon.setVerificationStatus(status);
        salonRepository.save(salon);
        audit(admin, "VERIFY_SALON", "Salon", salonId, status.name());
    }

    public void moderateReview(User admin, Long reviewId, ReviewStatus newStatus) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));
        review.setStatus(newStatus);
        reviewRepository.save(review);
        audit(admin, "MODERATE_REVIEW", "Review", reviewId, newStatus.name());
    }

    @Transactional(readOnly = true)
    public Page<Booking> listBookings(Pageable pageable) {
        return bookingRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> listAuditLogs(Pageable pageable) {
        return auditLogRepository.findByOrderByPerformedAtDesc(pageable);
    }

    private void audit(User admin, String action, String targetType, Long targetId, String details) {
        AuditLog log = new AuditLog();
        log.setAdminId(admin.getId());
        log.setAdminEmail(admin.getEmail());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }
}
