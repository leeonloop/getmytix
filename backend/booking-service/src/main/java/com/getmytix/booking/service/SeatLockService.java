package com.getmytix.booking.service;

import java.time.Duration;
import java.util.List;

/**
 * Fast, TTL-based seat locking during checkout.
 * WHY an interface with two implementations: locally (and in tests) an in-memory
 * map is enough and needs zero infrastructure; in production with multiple
 * booking-service instances, locks must live in Redis so every instance sees
 * the same lock. The booking logic does not change - only the Spring profile.
 * Note the DB SeatReservation unique constraint remains the ultimate guard in
 * both modes; this lock is the fast path that rejects conflicts early.
 */
public interface SeatLockService {

    /**
     * Atomically locks ALL seats or NONE (a partial lock would strand the user
     * with half their seats). Returns false if any seat is already locked.
     */
    boolean tryLock(Long showId, List<String> seatLabels, String bookingCode, Duration ttl);

    /** Releases locks held by this booking (cancel / expiry). */
    void release(Long showId, List<String> seatLabels, String bookingCode);
}
