package com.getmytix.booking.dto;

import com.getmytix.booking.entity.Booking;
import com.getmytix.booking.entity.BookingStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() { }

    /** One reserved seat the user picked, with the price shown to them. */
    public record SeatItem(
            Long seatId,
            @NotBlank String label,
            @NotNull @DecimalMin("0.0") BigDecimal price) { }

    /**
     * Lock request - two shapes:
     *  - reserved seating: seatItems = [{label:"D7",price:320}, ...]
     *  - general admission: categoryId + categoryName + quantity + unitPrice
     * eventTitle/showTime are snapshots for the ticket (see Booking entity).
     * totalAmount from the client is IGNORED for pricing - the server recomputes
     * it from seat prices. WHY: a tampered client must not be able to pay Rs.1
     * for a Rs.3000 seat by editing the request JSON.
     */
    public record LockRequest(
            @NotNull Long showId,
            String eventTitle,
            LocalDateTime showTime,
            @Valid List<SeatItem> seatItems,
            Long categoryId,
            String categoryName,
            @Positive Integer quantity,
            @DecimalMin("0.0") BigDecimal unitPrice,
            BigDecimal totalAmount) { }

    public record ConfirmRequest(@NotNull Long paymentId) { }

    public record BookingResponse(Long id, String bookingCode, Long userId, Long showId,
                                  String eventTitle, LocalDateTime showTime, String seatLabels,
                                  BigDecimal totalAmount, BookingStatus status,
                                  Instant expiresAt, Long paymentId, String qrPayload,
                                  Instant createdAt) {
        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getBookingCode(), b.getUserId(), b.getShowId(),
                    b.getEventTitle(), b.getShowTime(), b.getSeatLabels(), b.getTotalAmount(),
                    b.getStatus(), b.getExpiresAt(), b.getPaymentId(), b.getQrPayload(),
                    b.getCreatedAt());
        }
    }
}
