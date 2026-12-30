package com.getmytix.catalog.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A movie / event / concert listing. Note organizerId is a plain Long, not a
 * @ManyToOne to a User entity - WHY: users live in user-service's database.
 * Across microservices we reference by id only; a JPA relation would imply a
 * shared database and destroy service independence.
 */
@Entity
@Table(name = "events")
public class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType type;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String city;

    private String language;
    private String genre;
    private Integer durationMins;
    private Double rating;
    private String posterUrl;

    /** User id of the organizer who owns this listing (null for admin-created). */
    private Long organizerId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Event() { }

    public Event(EventType type, String title, String description, String city, String language,
                 String genre, Integer durationMins, Double rating, String posterUrl, Long organizerId) {
        this.type = type; this.title = title; this.description = description; this.city = city;
        this.language = language; this.genre = genre; this.durationMins = durationMins;
        this.rating = rating; this.posterUrl = posterUrl; this.organizerId = organizerId;
    }

    public Long getId() { return id; }
    public EventType getType() { return type; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCity() { return city; }
    public String getLanguage() { return language; }
    public String getGenre() { return genre; }
    public Integer getDurationMins() { return durationMins; }
    public Double getRating() { return rating; }
    public String getPosterUrl() { return posterUrl; }
    public Long getOrganizerId() { return organizerId; }
    public Instant getCreatedAt() { return createdAt; }
}
