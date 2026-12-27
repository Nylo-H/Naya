package com.beautyplatform.bookings.application;

import com.beautyplatform.availabilities.application.AvailabilityService;
import com.beautyplatform.availabilities.domain.WeeklyScheduleRepository;
import com.beautyplatform.availabilities.presentation.dto.AvailableSlotResponse;
import com.beautyplatform.notifications.application.NotificationService;
import com.beautyplatform.notifications.domain.NotificationType;
import com.beautyplatform.reliability.application.ReliabilityService;
import com.beautyplatform.reliability.domain.ReliabilityEventType;
import com.beautyplatform.bookings.domain.Booking;
import com.beautyplatform.bookings.domain.BookingRepository;
import com.beautyplatform.bookings.domain.BookingStatus;
import com.beautyplatform.bookings.presentation.dto.BookingResponse;
import com.beautyplatform.bookings.presentation.dto.CreateBookingRequest;
import com.beautyplatform.common.exception.BusinessException;
import com.beautyplatform.common.exception.ErrorCode;
import com.beautyplatform.common.exception.ResourceNotFoundException;
import com.beautyplatform.professionals.domain.ProfessionalProfile;
import com.beautyplatform.professionals.domain.ProfessionalProfileRepository;
import com.beautyplatform.services.domain.HaircareService;
import com.beautyplatform.services.domain.HaircareServiceRepository;
import com.beautyplatform.services.domain.ServiceProviderType;
import com.beautyplatform.users.domain.User;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final HaircareServiceRepository serviceRepository;
    private final ProfessionalProfileRepository profileRepository;
    private final AvailabilityService availabilityService;
    private final WeeklyScheduleRepository weeklyScheduleRepository;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ReliabilityService reliabilityService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private NotificationService notificationService;

    public BookingService(BookingRepository bookingRepository,
                          HaircareServiceRepository serviceRepository,
                          ProfessionalProfileRepository profileRepository,
                          AvailabilityService availabilityService,
                          WeeklyScheduleRepository weeklyScheduleRepository) {
        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
        this.profileRepository = profileRepository;
        this.availabilityService = availabilityService;
        this.weeklyScheduleRepository = weeklyScheduleRepository;
    }

    public BookingResponse create(User client, CreateBookingRequest request) {
        HaircareService svc = serviceRepository.findById(request.serviceId())
                .orElseThrow(() -> new ResourceNotFoundException("Service", "id", request.serviceId()));

        if (!request.startAt().isAfter(Instant.now())) {
            throw new BusinessException("booking.start_in_past", ErrorCode.BAD_REQUEST);
        }

        Instant endAt = request.startAt().plusSeconds(svc.getDurationMinutes() * 60L);

        ProfessionalProfile profile = profileRepository.findById(svc.getProviderId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "id", svc.getProviderId()));

        // Validate that the slot falls within the professional's availability schedule (if one exists)
        String providerType = svc.getProviderType().name();
        LocalDate bookingDate = request.startAt().atZone(ZoneOffset.UTC).toLocalDate();
        boolean hasSchedule = weeklyScheduleRepository
                .findByProviderTypeAndProviderIdAndActiveTrue(providerType, profile.getId()).isPresent();
        if (hasSchedule) {
            List<AvailableSlotResponse> availableSlots = availabilityService.getAvailableSlots(
                    providerType, profile.getId(), bookingDate, svc.getDurationMinutes());
            boolean slotAvailable = availableSlots.stream()
                    .anyMatch(slot -> slot.startAt().equals(request.startAt()));
            if (!slotAvailable) {
                throw new BusinessException("booking.outside_availability", ErrorCode.CONFLICT);
            }
        }
        // No schedule = no restriction (MVP: professional always available)

        List<Booking> conflicts = bookingRepository.findConflictingBookings(
                profile.getId(), request.startAt(), endAt);
        if (!conflicts.isEmpty()) {
            throw new BusinessException("booking.conflict", ErrorCode.CONFLICT);
        }

        Booking booking = new Booking();
        booking.setReference(UUID.randomUUID().toString());
        booking.setClientId(client.getId());
        booking.setProfessionalId(profile.getId());
        booking.setServiceId(svc.getId());
        booking.setStartAt(request.startAt());
        booking.setEndAt(endAt);
        booking.setTotalPrice(svc.getPrice());
        booking.setCurrency(svc.getCurrency());
        booking.setDurationMinutes(svc.getDurationMinutes());
        booking.setClientNote(request.clientNote());
        booking.setBookingStatus(BookingStatus.PENDING);

        BookingResponse saved = BookingResponse.from(bookingRepository.save(booking));
        // Notify professional about new booking
        if (notificationService != null) {
            notificationService.notify(profile.getUserId(), NotificationType.BOOKING_CREATED,
                    "Nouvelle réservation", "Vous avez reçu une nouvelle demande de réservation",
                    saved.id().toString());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getMyBookings(User user, Pageable pageable) {
        return bookingRepository.findByClientId(user.getId(), pageable).map(BookingResponse::from);
    }

    @Transactional(readOnly = true)
    public BookingResponse getByReference(String reference, User user) {
        Booking booking = bookingRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "reference", reference));
        boolean isClient = booking.getClientId().equals(user.getId());
        boolean isProfessional = profileRepository.findByUserId(user.getId())
                .map(p -> p.getId().equals(booking.getProfessionalId())).orElse(false);
        if (!isClient && !isProfessional) {
            throw new BusinessException("booking.access_denied", ErrorCode.FORBIDDEN);
        }
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getProfessionalBookings(User professional, Pageable pageable) {
        ProfessionalProfile profile = profileRepository.findByUserId(professional.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", "userId", professional.getId()));
        return bookingRepository.findByProfessionalId(profile.getId(), pageable).map(BookingResponse::from);
    }

    public BookingResponse confirmBooking(User professional, String reference) {
        Booking booking = getBookingForProfessional(professional, reference);
        if (booking.getBookingStatus() != BookingStatus.PENDING) {
            throw new BusinessException("booking.invalid_transition", ErrorCode.BAD_REQUEST);
        }
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingResponse completeBooking(User professional, String reference) {
        Booking booking = getBookingForProfessional(professional, reference);
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("booking.invalid_transition", ErrorCode.BAD_REQUEST);
        }
        booking.setBookingStatus(BookingStatus.COMPLETED);
        BookingResponse response = BookingResponse.from(bookingRepository.save(booking));
        if (reliabilityService != null) {
            reliabilityService.recordEvent(booking.getProfessionalId(),
                    ReliabilityEventType.BOOKING_COMPLETED, booking.getId().toString(),
                    new java.math.BigDecimal("0.5"), null);
        }
        return response;
    }

    public BookingResponse cancelByClient(User client, String reference, String reason) {
        Booking booking = bookingRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "reference", reference));
        if (!booking.getClientId().equals(client.getId())) {
            throw new BusinessException("booking.access_denied", ErrorCode.FORBIDDEN);
        }
        if (booking.isTerminal()) {
            throw new BusinessException("booking.invalid_transition", ErrorCode.BAD_REQUEST);
        }
        booking.setBookingStatus(BookingStatus.CANCELLED_BY_CLIENT);
        booking.setCancellationReason(reason);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingResponse cancelByProfessional(User professional, String reference, String reason) {
        Booking booking = getBookingForProfessional(professional, reference);
        if (booking.isTerminal()) {
            throw new BusinessException("booking.invalid_transition", ErrorCode.BAD_REQUEST);
        }
        booking.setBookingStatus(BookingStatus.CANCELLED_BY_PROFESSIONAL);
        booking.setCancellationReason(reason);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    public BookingResponse markNoShow(User professional, String reference, boolean clientNoShow) {
        Booking booking = getBookingForProfessional(professional, reference);
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("booking.invalid_transition", ErrorCode.BAD_REQUEST);
        }
        booking.setBookingStatus(clientNoShow ? BookingStatus.NO_SHOW_CLIENT : BookingStatus.NO_SHOW_PROFESSIONAL);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    private Booking getBookingForProfessional(User professional, String reference) {
        Booking booking = bookingRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "reference", reference));
        boolean isProfessional = profileRepository.findByUserId(professional.getId())
                .map(p -> p.getId().equals(booking.getProfessionalId())).orElse(false);
        if (!isProfessional) {
            throw new BusinessException("booking.access_denied", ErrorCode.FORBIDDEN);
        }
        return booking;
    }
}
