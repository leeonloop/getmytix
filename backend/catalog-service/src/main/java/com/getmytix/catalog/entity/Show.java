package com.getmytix.catalog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * One screening/performance of an Event at a Venue at a time.
 * Event vs Show split is the core modelling idea (like BookMyShow): the movie
 * exists once, but it plays at many venues/times, each with its own seats.
 */
@Entity
@Table(name = "shows")
public class Show {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(nullable = false)
    private LocalDateTime startTime;

    protected Show() { }
    public Show(Event event, Venue venue, LocalDateTime startTime) {
        this.event = event; this.venue = venue; this.startTime = startTime;
    }
    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public Venue getVenue() { return venue; }
    public LocalDateTime getStartTime() { return startTime; }
}
