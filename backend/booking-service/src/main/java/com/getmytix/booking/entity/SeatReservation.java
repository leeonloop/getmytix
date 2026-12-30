package com.getmytix.booking.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * The double-booking guard. One row per locked/booked seat, with a UNIQUE
 * constraint on (show_id, seat_label).
 * WHY a DB constraint and not just the in-memory/Redis lock: locks can expire,
 * be evicted, or a second app instance may not share memory. The database
 * unique constraint is the final, always-correct line of defence - two
 * transactions physically cannot both insert ("show 5", "D7").
 * Rows are deleted on cancel/expire, which is what frees the seat again.
 */
@Entity
@Table(name = "seat_reservations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"show_id", "seat_label"}))
public class SeatReservation {
    public enum Status { LOCKED, BOOKED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "show_id", nullable = false) private Long showId;
    @Column(name = "seat_label", nullable = false) private String seatLabel;
    @Column(nullable = false) private Long bookingId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false) private Instant expiresAt;

    protected SeatReservation() { }

    public SeatReservation(Long showId, String seatLabel, Long bookingId,
                           Status status, Instant expiresAt) {
        this.showId = showId; this.seatLabel = seatLabel; this.bookingId = bookingId;
        this.status = status; this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public Long getShowId() { return showId; }
    public String getSeatLabel() { return seatLabel; }
    public Long getBookingId() { return bookingId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
}
