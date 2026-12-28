package com.beautyplatform.reliability.application;

import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.reliability.domain.ReliabilityEvent;
import com.beautyplatform.reliability.domain.ReliabilityEventRepository;
import com.beautyplatform.reliability.domain.ReliabilityEventType;
import com.beautyplatform.reliability.presentation.dto.ReliabilityResponse;
import com.beautyplatform.reviews.domain.ReviewRepository;
import com.beautyplatform.reviews.domain.ReviewStatus;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReliabilityService {

    private final ReliabilityEventRepository eventRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final ReviewRepository reviewRepository;
    private final ReliabilityScoreCalculator calculator;

    public ReliabilityService(ReliabilityEventRepository eventRepository,
                               ProfessionalProfileRepository profileRepository,
                               ReviewRepository reviewRepository,
                               ReliabilityScoreCalculator calculator) {
        this.eventRepository = eventRepository;
        this.profileRepository = profileRepository;
        this.reviewRepository = reviewRepository;
        this.calculator = calculator;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordEvent(Long professionalId, ReliabilityEventType type,
                             String sourceId, BigDecimal impact, String notes) {
        // Idempotence: skip if event already recorded
        if (eventRepository.existsByProfessionalIdAndEventTypeAndSourceId(professionalId, type, sourceId)) {
            return;
        }
        try {
            ReliabilityEvent event = new ReliabilityEvent();
            event.setProfessionalId(professionalId);
            event.setEventType(type);
            event.setSourceId(sourceId);
            event.setScoreImpact(impact);
            event.setNotes(notes);
            eventRepository.save(event);
        } catch (DataIntegrityViolationException e) {
            // Race condition — another thread inserted concurrently, ignore
        }
    }

    @Transactional(readOnly = true)
    public ReliabilityResponse getScore(Long professionalId) {
        ProfessionalProfile profile = profileRepository.findById(professionalId)
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", professionalId));

        List<ReliabilityEvent> events = eventRepository.findByProfessionalIdOrderByOccurredAtDesc(professionalId);

        if (events.isEmpty()) {
            return new ReliabilityResponse(professionalId, null, "NEW_PROFILE",
                    profile.getCompletedBookingsCount(), 0);
        }

        BigDecimal score = calculator.calculate(events);
        int verifiedReviews = (int) reviewRepository
                .findByProfessionalIdAndStatus(professionalId, ReviewStatus.PUBLISHED,
                        org.springframework.data.domain.Pageable.unpaged())
                .getTotalElements();

        return new ReliabilityResponse(professionalId, score, "ACTIVE",
                profile.getCompletedBookingsCount(), verifiedReviews);
    }

    @Transactional(readOnly = true)
    public List<ReliabilityEvent> getHistory(Long professionalId) {
        return eventRepository.findByProfessionalIdOrderByOccurredAtDesc(professionalId);
    }
}
