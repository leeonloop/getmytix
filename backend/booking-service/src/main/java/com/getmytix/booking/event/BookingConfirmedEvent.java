package com.getmytix.booking.event;

import java.math.BigDecimal;

/**
 * Fact published when a booking is confirmed. Other services (notification)
 * react to it without booking-service knowing they exist - loose coupling via
 * events instead of a chain of synchronous HTTP calls that can all fail.
 */
public record BookingConfirmedEvent(Long bookingId, String bookingCode, Long userId,
                                    Long showId, String eventTitle, String seatLabels,
                                    BigDecimal totalAmount) { }
