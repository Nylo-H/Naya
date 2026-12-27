package com.beautyplatform.bookings.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByReference(String reference);

    Page<Booking> findByClientId(Long clientId, Pageable pageable);

    Page<Booking> findByProfessionalId(Long professionalId, Pageable pageable);

    List<BookingStatus> TERMINAL_STATUSES = Arrays.asList(
            BookingStatus.CANCELLED_BY_CLIENT,
            BookingStatus.CANCELLED_BY_PROFESSIONAL,
            BookingStatus.NO_SHOW_CLIENT,
            BookingStatus.NO_SHOW_PROFESSIONAL
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.professionalId = :profId " +
           "AND b.bookingStatus NOT IN :excludedStatuses " +
           "AND b.startAt < :endAt AND b.endAt > :startAt")
    List<Booking> findConflictingBookings(
            @Param("profId") Long profId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt,
            @Param("excludedStatuses") List<BookingStatus> excludedStatuses);

    default List<Booking> findConflictingBookings(Long profId, Instant startAt, Instant endAt) {
        return findConflictingBookings(profId, startAt, endAt, TERMINAL_STATUSES);
    }
}
