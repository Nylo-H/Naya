package com.beautyplatform.bookings.presentation.dto;

import com.beautyplatform.bookings.domain.Booking;
import java.time.Instant;

public record BookingResponse(
        Long id,
        String reference,
        Long clientId,
        Long professionalId,
        Long salonId,
        Long serviceId,
        Instant startAt,
        Instant endAt,
        String bookingStatus,
        Long totalPrice,
        String currency,
        Integer durationMinutes,
        String clientNote,
        String cancellationReason,
        Instant createdAt
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(), b.getReference(), b.getClientId(), b.getProfessionalId(),
                b.getSalonId(), b.getServiceId(), b.getStartAt(), b.getEndAt(),
                b.getBookingStatus().name(), b.getTotalPrice(), b.getCurrency(),
                b.getDurationMinutes(), b.getClientNote(), b.getCancellationReason(),
                b.getCreatedAt()
        );
    }
}
