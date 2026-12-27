package com.beautyplatform.bookings.application;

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
import com.beautyplatform.users.domain.User;
import java.time.Instant;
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

    public BookingService(BookingRepository bookingRepository,
                          HaircareServiceRepository serviceRepository,
                          ProfessionalProfileRepository profileRepository) {
        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
        this.profileRepository = profileRepository;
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

        return BookingResponse.from(bookingRepository.save(booking));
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
}
