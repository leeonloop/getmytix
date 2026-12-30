package com.getmytix.booking;

import com.getmytix.booking.dto.BookingDtos.*;
import com.getmytix.booking.entity.BookingStatus;
import com.getmytix.booking.repository.BookingRepository;
import com.getmytix.booking.service.BookingService;
import com.getmytix.booking.service.InMemorySeatLockService;
import com.getmytix.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.*;

/**
 * The critical booking guarantees: no double-booking, expiry releases seats,
 * confirm/cancel lifecycle. Each test uses a fresh showId so tests are isolated
 * even though they share one H2 database.
 */
@SpringBootTest
class BookingServiceTest {

    @Autowired BookingService bookings;
    @Autowired BookingRepository bookingRepo;

    private static final AtomicLong SHOW = new AtomicLong(9000);

    private LockRequest reserved(long showId, String... labels) {
        var items = java.util.Arrays.stream(labels)
                .map(l -> new SeatItem(null, l, new BigDecimal("320"))).toList();
        return new LockRequest(showId, "Monsoon Heist", LocalDateTime.now().plusDays(1),
                items, null, null, null, null, null);
    }

    @Test
    void lockCreatesPendingBookingWithServerComputedTotal() {
        long show = SHOW.incrementAndGet();
        var res = bookings.lock(1L, reserved(show, "D7", "D8"));
        assertThat(res.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(res.bookingCode()).startsWith("GTX-");
        assertThat(res.totalAmount()).isEqualByComparingTo("640"); // 2 x 320, computed server-side
        assertThat(res.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void secondLockOnSameSeatFails() {
        long show = SHOW.incrementAndGet();
        bookings.lock(1L, reserved(show, "E5"));
        // Another user, same seat -> conflict. This is THE double-booking test.
        assertThatThrownBy(() -> bookings.lock(2L, reserved(show, "E5")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already booked or locked");
    }

    @Test
    void lockWithOneTakenSeatLocksNothing() {
        long show = SHOW.incrementAndGet();
        bookings.lock(1L, reserved(show, "F1"));
        assertThatThrownBy(() -> bookings.lock(2L, reserved(show, "F1", "F2")))
                .isInstanceOf(BusinessException.class);
        // F2 must still be free (all-or-nothing), so user 3 can take it.
        var res = bookings.lock(3L, reserved(show, "F2"));
        assertThat(res.status()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void confirmMarksBookedAndIsIdempotent() {
        long show = SHOW.incrementAndGet();
        var locked = bookings.lock(1L, reserved(show, "G3"));
        var confirmed = bookings.confirm(1L, locked.id(), 555L);
        assertThat(confirmed.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(confirmed.paymentId()).isEqualTo(555L);
        assertThat(confirmed.qrPayload()).contains(locked.bookingCode());
        // Retry confirm -> same result, no error.
        assertThat(bookings.confirm(1L, locked.id(), 555L).status())
                .isEqualTo(BookingStatus.CONFIRMED);
        // Confirmed seat can never be re-locked.
        assertThatThrownBy(() -> bookings.lock(2L, reserved(show, "G3")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void cancelReleasesSeats() {
        long show = SHOW.incrementAndGet();
        var locked = bookings.lock(1L, reserved(show, "H9"));
        bookings.cancel(1L, locked.id());
        var relocked = bookings.lock(2L, reserved(show, "H9")); // free again
        assertThat(relocked.status()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void expiryReleasesSeats() {
        long show = SHOW.incrementAndGet();
        var locked = bookings.lock(1L, reserved(show, "I4"));
        // Simulate the 5-minute window passing, then run the expiry job directly.
        var entity = bookingRepo.findById(locked.id()).orElseThrow();
        entity.setExpiresAt(Instant.now().minusSeconds(10));
        bookingRepo.save(entity);
        bookings.expireOverdueBookings();
        assertThat(bookings.get(1L, locked.id()).status()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(bookings.lock(2L, reserved(show, "I4")).status())
                .isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void generalAdmissionLockWorks() {
        long show = SHOW.incrementAndGet();
        var req = new LockRequest(show, "Sufi Night Live", LocalDateTime.now().plusDays(3),
                null, 10L, "VIP", 2, new BigDecimal("2999"), null);
        var res = bookings.lock(1L, req);
        assertThat(res.seatLabels()).isEqualTo("VIP x2");
        assertThat(res.totalAmount()).isEqualByComparingTo("5998");
        // Another buyer of the same zone is not blocked by a false seat conflict.
        assertThat(bookings.lock(2L, req).status()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void otherUsersBookingIsInvisible() {
        long show = SHOW.incrementAndGet();
        var locked = bookings.lock(1L, reserved(show, "J2"));
        assertThatThrownBy(() -> bookings.get(999L, locked.id()))
                .hasMessageContaining("not found");
    }

    @Test
    void inMemoryLockIsAtomicAndReleasable() {
        var locks = new InMemorySeatLockService();
        assertThat(locks.tryLock(1L, List.of("A1"), "GTX-AAAAAA", Duration.ofMinutes(5))).isTrue();
        assertThat(locks.tryLock(1L, List.of("A1"), "GTX-BBBBBB", Duration.ofMinutes(5))).isFalse();
        locks.release(1L, List.of("A1"), "GTX-AAAAAA");
        assertThat(locks.tryLock(1L, List.of("A1"), "GTX-BBBBBB", Duration.ofMinutes(5))).isTrue();
    }
}
