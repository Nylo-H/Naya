package com.beautyplatform.bookings.domain;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    COMPLETED,
    CANCELLED_BY_CLIENT,
    CANCELLED_BY_PROFESSIONAL,
    NO_SHOW_CLIENT,
    NO_SHOW_PROFESSIONAL
}
