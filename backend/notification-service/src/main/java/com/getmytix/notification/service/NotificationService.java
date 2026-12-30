package com.getmytix.notification.service;

import com.getmytix.common.NotFoundException;
import com.getmytix.notification.dto.NotificationDtos.*;
import com.getmytix.notification.email.EmailSender;
import com.getmytix.notification.entity.Notification;
import com.getmytix.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Creates notifications + fires the matching email. Both the REST admin
 * endpoint and the Kafka consumer funnel through create(), so behaviour
 * (persistence + email) is identical no matter how the notification was triggered.
 */
@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final EmailSender emailSender;

    public NotificationService(NotificationRepository notifications, EmailSender emailSender) {
        this.notifications = notifications;
        this.emailSender = emailSender;
    }

    @Transactional
    public NotificationResponse create(Long userId, String type, String title, String message) {
        Notification saved = notifications.save(new Notification(userId, type, title, message));
        emailSender.send(userId, title, message);
        return NotificationResponse.from(saved);
    }

    /** Convenience used by the booking-confirmed event consumer. */
    @Transactional
    public NotificationResponse bookingConfirmed(Long userId, String bookingCode,
                                                 String eventTitle, String seatLabels) {
        return create(userId, "BOOKING_CONFIRMED",
                "Booking confirmed: " + bookingCode,
                "Your tickets for " + eventTitle + " (" + seatLabels + ") are confirmed. "
                        + "Show the QR code on your ticket at entry.");
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications(Long userId) {
        return notifications.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadFlagFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification n = notifications.findById(notificationId)
                .filter(x -> x.getUserId().equals(userId)) // own notifications only
                .orElseThrow(() -> new NotFoundException("Notification not found: " + notificationId));
        n.setReadFlag(true);
        return NotificationResponse.from(notifications.save(n));
    }
}
