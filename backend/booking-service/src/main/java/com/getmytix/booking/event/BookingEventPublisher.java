package com.getmytix.booking.event;

/** Publishes booking facts. Kafka in prod profile, logging no-op otherwise. */
public interface BookingEventPublisher {
    void publishBookingConfirmed(BookingConfirmedEvent event);
}
