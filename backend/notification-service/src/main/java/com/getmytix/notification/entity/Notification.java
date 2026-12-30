package com.getmytix.notification.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** One in-app notification. userId references user-service by id only. */
@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private Long userId;

    /** e.g. BOOKING_CONFIRMED, BOOKING_CANCELLED, PROMO - lets UI pick an icon. */
    @Column(nullable = false) private String type;

    @Column(nullable = false) private String title;
    @Column(length = 2000) private String message;

    @Column(nullable = false) private boolean readFlag = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Notification() { }

    public Notification(Long userId, String type, String title, String message) {
        this.userId = userId; this.type = type; this.title = title; this.message = message;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isReadFlag() { return readFlag; }
    public void setReadFlag(boolean readFlag) { this.readFlag = readFlag; }
    public Instant getCreatedAt() { return createdAt; }
}
