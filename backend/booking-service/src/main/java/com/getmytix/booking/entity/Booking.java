package com.getmytix.booking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * A booking. eventTitle/showTime are SNAPSHOTS copied at lock time - WHY: if the
 * organizer later renames the event or reschedules, the customer's ticket must
 * still show what they bought. It also means booking-service never needs a join
 * (or a synchronous call) to catalog just to render "My Bookings".
 * userId/showId are plain ids: they belong to other services' databases.
 */
@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-friendly code shown on the ticket, e.g. GTX-8F3K2A. */
    @Column(nullable = false, unique = true)
    private String bookingCode;

    @Column(nullable = false) private Long userId;
    @Column(nullable = false) private Long showId;

    private String eventTitle;
    private LocalDateTime showTime;

    /** Comma-separated labels, e.g. "D7,D8" or "VIP x2" for general admission. */
    @Column(length = 1000)
    private String seatLabels;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.PENDING;

    /** PENDING bookings die at this instant and their seats are released. */
    @Column(nullable = false)
    private Instant expiresAt;

    private Long paymentId;

    /** Payload encoded into the entry QR code once confirmed. */
    @Column(length = 1000)
    private String qrPayload;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Booking() { }

    public Booking(String bookingCode, Long userId, Long showId, String eventTitle,
                   LocalDateTime showTime, String seatLabels, BigDecimal totalAmount,
                   Instant expiresAt) {
        this.bookingCode = bookingCode; this.userId = userId; this.showId = showId;
        this.eventTitle = eventTitle; this.showTime = showTime; this.seatLabels = seatLabels;
        this.totalAmount = totalAmount; this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public String getBookingCode() { return bookingCode; }
    public Long getUserId() { return userId; }
    public Long getShowId() { return showId; }
    public String getEventTitle() { return eventTitle; }
    public LocalDateTime getShowTime() { return showTime; }
    public String getSeatLabels() { return seatLabels; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
    public String getQrPayload() { return qrPayload; }
    public void setQrPayload(String qrPayload) { this.qrPayload = qrPayload; }
    public Instant getCreatedAt() { return createdAt; }
}
