package com.getmytix.catalog.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * A pricing tier for a show (PREMIUM/GOLD/SILVER in a cinema, VIP/GENERAL at a
 * concert). WHY BigDecimal for price, never double: binary floating point cannot
 * represent 0.1 exactly, and money rounding bugs are the worst kind.
 * reservedSeating=true  -> individual numbered seats exist (cinema).
 * reservedSeating=false -> general admission zone, only a capacity count (concert).
 */
@Entity
@Table(name = "seat_categories")
public class SeatCategory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @Column(nullable = false) private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false) private int totalSeats;
    @Column(nullable = false) private boolean reservedSeating;

    protected SeatCategory() { }
    public SeatCategory(Show show, String name, BigDecimal price, int totalSeats, boolean reservedSeating) {
        this.show = show; this.name = name; this.price = price;
        this.totalSeats = totalSeats; this.reservedSeating = reservedSeating;
    }
    public Long getId() { return id; }
    public Show getShow() { return show; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getTotalSeats() { return totalSeats; }
    public boolean isReservedSeating() { return reservedSeating; }
}
