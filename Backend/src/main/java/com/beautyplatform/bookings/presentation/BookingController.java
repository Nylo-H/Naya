package com.beautyplatform.bookings.presentation;

import com.beautyplatform.bookings.application.BookingService;
import com.beautyplatform.bookings.presentation.dto.BookingResponse;
import com.beautyplatform.bookings.presentation.dto.CancelBookingRequest;
import com.beautyplatform.bookings.presentation.dto.CreateBookingRequest;
import com.beautyplatform.bookings.presentation.dto.NoShowRequest;
import com.beautyplatform.common.response.ApiResponse;
import com.beautyplatform.common.security.CurrentUser;
import com.beautyplatform.users.domain.User;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> create(
            @CurrentUser User user, @Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(bookingService.create(user, request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Page<BookingResponse>>> getMyBookings(
            @CurrentUser User user, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.getMyBookings(user, pageable)));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ApiResponse<BookingResponse>> getByReference(
            @PathVariable String reference, @CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.getByReference(reference, user)));
    }

    @GetMapping("/professional/me")
    public ResponseEntity<ApiResponse<Page<BookingResponse>>> getProfessionalBookings(
            @CurrentUser User user, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.getProfessionalBookings(user, pageable)));
    }

    @PatchMapping("/{reference}/confirm")
    public ResponseEntity<ApiResponse<BookingResponse>> confirm(
            @PathVariable String reference, @CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.confirmBooking(user, reference)));
    }

    @PatchMapping("/{reference}/complete")
    public ResponseEntity<ApiResponse<BookingResponse>> complete(
            @PathVariable String reference, @CurrentUser User user) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.completeBooking(user, reference)));
    }

    @PostMapping("/{reference}/cancel")
    public ResponseEntity<ApiResponse<BookingResponse>> cancel(
            @PathVariable String reference, @CurrentUser User user,
            @RequestBody(required = false) CancelBookingRequest request) {
        String reason = request != null ? request.reason() : null;
        // Allow both client and professional cancellation based on identity
        try {
            return ResponseEntity.ok(ApiResponse.success(bookingService.cancelByClient(user, reference, reason)));
        } catch (com.beautyplatform.common.exception.BusinessException e) {
            if ("booking.access_denied".equals(e.getMessageKey())) {
                return ResponseEntity.ok(ApiResponse.success(bookingService.cancelByProfessional(user, reference, reason)));
            }
            throw e;
        }
    }

    @PatchMapping("/{reference}/no-show")
    public ResponseEntity<ApiResponse<BookingResponse>> noShow(
            @PathVariable String reference, @CurrentUser User user,
            @Valid @RequestBody NoShowRequest request) {
        return ResponseEntity.ok(ApiResponse.success(bookingService.markNoShow(user, reference, request.clientNoShow())));
    }
}
