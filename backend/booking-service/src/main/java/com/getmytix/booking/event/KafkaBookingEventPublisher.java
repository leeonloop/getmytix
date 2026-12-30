package com.getmytix.booking.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka publisher (profile "kafka"). Key = bookingCode so all events for one
 * booking land on the same partition and stay ordered. JSON payload keeps the
 * contract language-neutral for future consumers.
 */
@Component
@Profile("kafka")
public class KafkaBookingEventPublisher implements BookingEventPublisher {

    public static final String TOPIC = "booking-confirmed";

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper objectMapper;

    public KafkaBookingEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper objectMapper) {
        this.kafka = kafka;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishBookingConfirmed(BookingConfirmedEvent event) {
        try {
            kafka.send(TOPIC, event.bookingCode(), objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            // Serialization of our own record should never fail; if it does, fail
            // loudly rather than silently dropping a confirmation notification.
            throw new IllegalStateException("Could not serialize booking event", e);
        }
    }
}
