package com.getmytix.catalog.entity;

import jakarta.persistence.*;

/**
 * One physical seat for a reserved-seating show (e.g. row D, seat 7 -> "D7").
 * Status here is catalogue-level (AVAILABLE/BLOCKED for maintenance).
 * Live lock/booked state during checkout is owned by booking-service - WHY:
 * that state changes every second under contention, and keeping it in the
 * booking service means the read-heavy catalog never becomes the bottleneck
 * or the double-booking risk.
 */
@Entity
@Table(name = "seats", uniqueConstraints =
        @UniqueConstraint(columnNames = {"show_id", "row_label", "seat_number"}))
public class Seat {
    public enum Status { AVAILABLE, BLOCKED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private SeatCategory category;

    @Column(name = "row_label", nullable = false) private String rowLabel;
    @Column(name = "seat_number", nullable = false) private int seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.AVAILABLE;

    protected Seat() { }
    public Seat(Show show, SeatCategory category, String rowLabel, int seatNumber) {
        this.show = show; this.category = category;
        this.rowLabel = rowLabel; this.seatNumber = seatNumber;
    }
    public String label() { return rowLabel + seatNumber; }
    public Long getId() { return id; }
    public Show getShow() { return show; }
    public SeatCategory getCategory() { return category; }
    public String getRowLabel() { return rowLabel; }
    public int getSeatNumber() { return seatNumber; }
    public Status getStatus() { return status; }
}
