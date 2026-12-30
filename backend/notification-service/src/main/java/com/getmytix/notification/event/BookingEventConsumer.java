package com.getmytix.notification.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.getmytix.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes "booking-confirmed" events (kafka profile) and turns each into an
 * in-app notification + email.
 * WHY event-driven: booking-service confirms instantly without waiting for
 * email delivery, and if notification-service is down, Kafka retains the
 * event and we catch up on restart - no lost confirmations.
 * Payload is parsed as generic JSON (not a shared class) so the two services
 * can evolve independently as long as field names stay compatible.
 */
@Component
@Profile("kafka")
public class BookingEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(BookingEventConsumer.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public BookingEventConsumer(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "booking-confirmed", groupId = "notification-service")
    public void onBookingConfirmed(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            notificationService.bookingConfirmed(
                    node.get("userId").asLong(),
                    node.get("bookingCode").asText(),
                    node.path("eventTitle").asText("your event"),
                    node.path("seatLabels").asText(""));
            log.info("Notification created from booking-confirmed event {}", node.get("bookingCode"));
        } catch (Exception e) {
            // Log and swallow: one poison message must not block the partition
            // forever. Production would route it to a dead-letter topic.
            log.error("Failed to process booking-confirmed payload: {}", payload, e);
        }
    }
}
