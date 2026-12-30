package com.getmytix.booking.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Default publisher: just logs. WHY: the app must run end-to-end with zero
 * infrastructure for dev/demo; the event flow is visible in logs, and flipping
 * the "kafka" profile swaps in the real broker without touching booking logic.
 */
@Component
@Profile("!kafka")
public class LoggingBookingEventPublisher implements BookingEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LoggingBookingEventPublisher.class);

    @Override
    public void publishBookingConfirmed(BookingConfirmedEvent event) {
        log.info("EVENT booking-confirmed (logging publisher): {}", event);
    }
}
