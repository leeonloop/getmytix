package com.getmytix.booking.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default lock implementation: ConcurrentHashMap, no external infra.
 * Correct for a single instance (dev, demo, tests). The check-and-lock must be
 * atomic - two threads racing for seat D7 must not both see it free - so the
 * critical section is synchronized. Locking is short (map ops only), so a plain
 * monitor beats fancier striping here and is far easier to reason about.
 */
@Service
@Profile("!redis")
public class InMemorySeatLockService implements SeatLockService {

    private record Lock(String bookingCode, Instant expiresAt) { }

    private final ConcurrentHashMap<String, Lock> locks = new ConcurrentHashMap<>();

    private String key(Long showId, String seatLabel) {
        return showId + ":" + seatLabel;
    }

    @Override
    public synchronized boolean tryLock(Long showId, List<String> seatLabels,
                                        String bookingCode, Duration ttl) {
        Instant now = Instant.now();
        // Phase 1: check every seat (expired locks count as free).
        for (String label : seatLabels) {
            Lock existing = locks.get(key(showId, label));
            if (existing != null && existing.expiresAt().isAfter(now)
                    && !existing.bookingCode().equals(bookingCode)) {
                return false; // someone else holds it - lock nothing
            }
        }
        // Phase 2: all free -> take them all.
        Instant expiry = now.plus(ttl);
        for (String label : seatLabels) {
            locks.put(key(showId, label), new Lock(bookingCode, expiry));
        }
        return true;
    }

    @Override
    public synchronized void release(Long showId, List<String> seatLabels, String bookingCode) {
        for (String label : seatLabels) {
            // Only remove our own locks - never steal-release another booking's.
            locks.computeIfPresent(key(showId, label),
                    (k, lock) -> lock.bookingCode().equals(bookingCode) ? null : lock);
        }
    }
}
