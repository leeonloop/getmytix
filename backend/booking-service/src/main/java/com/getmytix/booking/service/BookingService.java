package com.getmytix.booking.service;

import com.getmytix.booking.client.CatalogClient;
import com.getmytix.booking.dto.BookingDtos.*;
import com.getmytix.booking.entity.Booking;
import com.getmytix.booking.entity.BookingStatus;
import com.getmytix.booking.entity.SeatReservation;
import com.getmytix.booking.event.BookingConfirmedEvent;
import com.getmytix.booking.event.BookingEventPublisher;
import com.getmytix.booking.repository.BookingRepository;
import com.getmytix.booking.repository.SeatReservationRepository;
import com.getmytix.common.BusinessException;
import com.getmytix.common.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The booking engine. Flow:
 *   lock()    -> seats held 5 minutes, booking PENDING (user goes to payment)
 *   confirm() -> payment succeeded, booking CONFIRMED, event published
 *   cancel() / expiry job -> seats released back to the pool
 *
 * Double-booking is prevented in layers (defence in depth):
 *   1. SeatLockService (in-memory/Redis) - fast atomic check-and-lock
 *   2. SeatReservation unique constraint - database-level final guard
 * Either layer alone would mostly work; together they cover crashes, multiple
 * instances and lock expiry races.
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // no 0/O/1/I/L confusion
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookings;
    private final SeatReservationRepository reservations;
    private final SeatLockService seatLocks;
    private final BookingEventPublisher eventPublisher;
    private final CatalogClient catalogClient;
    private final Duration lockTtl;
    private final boolean catalogValidationEnabled;

    public BookingService(BookingRepository bookings, SeatReservationRepository reservations,
                          SeatLockService seatLocks, BookingEventPublisher eventPublisher,
                          CatalogClient catalogClient,
                          @Value("${booking.lock.ttl-minutes:5}") long ttlMinutes,
                          @Value("${booking.validation.enabled:false}") boolean catalogValidationEnabled) {
        this.bookings = bookings;
        this.reservations = reservations;
        this.seatLocks = seatLocks;
        this.eventPublisher = eventPublisher;
        this.catalogClient = catalogClient;
        this.lockTtl = Duration.ofMinutes(ttlMinutes);
        this.catalogValidationEnabled = catalogValidationEnabled;
    }

    /**
     * Locks seats and creates a PENDING booking.
     * synchronized WHY: makes the check-existing-reservations + insert sequence
     * atomic within this JVM, so the friendly 409 path handles conflicts instead
     * of raw DB constraint errors. (Multi-instance: Redis lock + DB constraint
     * still protect correctness; this only improves error quality locally.)
     */
    @Transactional
    public synchronized BookingResponse lock(Long userId, LockRequest req) {
        if (catalogValidationEnabled) {
            catalogClient.showExists(req.showId()); // circuit-breaker protected, see CatalogClient
        }

        // Resolve the two request shapes into labels + server-computed total.
        List<String> labels = new ArrayList<>();
        BigDecimal total;
        String displayLabels;
        if (req.seatItems() != null && !req.seatItems().isEmpty()) {
            total = BigDecimal.ZERO;
            for (SeatItem item : req.seatItems()) {
                labels.add(item.label());
                total = total.add(item.price());
            }
            displayLabels = String.join(",", labels);
        } else if (req.quantity() != null && req.quantity() > 0 && req.unitPrice() != null) {
            // General admission: no fixed seat numbers, so reservation labels are
            // namespaced per booking below (after code generation) to avoid false
            // conflicts between two buyers of the same zone. Capacity enforcement
            // for GA zones belongs to catalog inventory checks at scale.
            total = req.unitPrice().multiply(BigDecimal.valueOf(req.quantity()));
            String zone = req.categoryName() != null ? req.categoryName() : "GENERAL";
            displayLabels = zone + " x" + req.quantity();
        } else {
            throw BusinessException.badRequest(
                    "Provide either seatItems (reserved) or quantity + unitPrice (general admission)");
        }

        String bookingCode = generateBookingCode();
        if (labels.isEmpty()) { // general admission path
            String zone = req.categoryName() != null ? req.categoryName() : "GENERAL";
            for (int i = 1; i <= req.quantity(); i++) {
                labels.add(zone + "-" + bookingCode + "-" + i);
            }
        }

        // Layer 2 check first for a clear error: already locked/booked in DB?
        var existing = reservations.findByShowIdAndSeatLabelIn(req.showId(), labels);
        if (!existing.isEmpty()) {
            throw BusinessException.conflict(
                    "Seat " + existing.get(0).getSeatLabel() + " is already booked or locked");
        }

        // Layer 1: atomic fast lock.
        if (!seatLocks.tryLock(req.showId(), labels, bookingCode, lockTtl)) {
            throw BusinessException.conflict("One or more selected seats were just taken");
        }

        Instant expiresAt = Instant.now().plus(lockTtl);
        try {
            Booking booking = bookings.save(new Booking(bookingCode, userId, req.showId(),
                    req.eventTitle(), req.showTime(), displayLabels, total, expiresAt));
            for (String label : labels) {
                reservations.save(new SeatReservation(req.showId(), label, booking.getId(),
                        SeatReservation.Status.LOCKED, expiresAt));
            }
            log.info("Locked {} seat(s) show={} booking={} user={}",
                    labels.size(), req.showId(), bookingCode, userId);
            return BookingResponse.from(booking);
        } catch (DataIntegrityViolationException e) {
            // Lost a race at the DB constraint: release the fast lock, report 409.
            seatLocks.release(req.showId(), labels, bookingCode);
            throw BusinessException.conflict("One or more selected seats were just taken");
        }
    }

    /** Payment succeeded -> confirm, mark seats BOOKED, publish the event. */
    @Transactional
    public BookingResponse confirm(Long userId, Long bookingId, Long paymentId) {
        Booking booking = findOwned(userId, bookingId);
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            // Idempotent confirm: a retried request (network blip) returns the
            // same confirmed booking instead of erroring or double-publishing.
            return BookingResponse.from(booking);
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw BusinessException.conflict("Booking is " + booking.getStatus() + " and cannot be confirmed");
        }
        if (booking.getExpiresAt().isBefore(Instant.now())) {
            expire(booking);
            throw BusinessException.conflict("Booking expired before payment completed; seats released");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentId(paymentId);
        booking.setQrPayload("GETMYTIX|" + booking.getBookingCode() + "|" + booking.getShowId()
                + "|" + booking.getSeatLabels());
        bookings.save(booking);
        reservations.findByBookingId(booking.getId())
                .forEach(r -> r.setStatus(SeatReservation.Status.BOOKED));
        eventPublisher.publishBookingConfirmed(new BookingConfirmedEvent(
                booking.getId(), booking.getBookingCode(), booking.getUserId(), booking.getShowId(),
                booking.getEventTitle(), booking.getSeatLabels(), booking.getTotalAmount()));
        log.info("Confirmed booking={} payment={}", booking.getBookingCode(), paymentId);
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking booking = findOwned(userId, bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.EXPIRED) {
            return BookingResponse.from(booking); // idempotent
        }
        releaseSeats(booking);
        booking.setStatus(BookingStatus.CANCELLED);
        bookings.save(booking);
        log.info("Cancelled booking={}", booking.getBookingCode());
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(Long userId) {
        return bookings.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse get(Long userId, Long bookingId) {
        return BookingResponse.from(findOwned(userId, bookingId));
    }

    /**
     * Expiry job: every minute, release seats of PENDING bookings whose payment
     * window closed. Without this, abandoned checkouts would block seats forever.
     * Public + separate from the @Scheduled wrapper so tests can call it directly
     * instead of waiting for the clock.
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void expireOverdueBookings() {
        var overdue = bookings.findByStatusAndExpiresAtBefore(BookingStatus.PENDING, Instant.now());
        overdue.forEach(this::expire);
        if (!overdue.isEmpty()) {
            log.info("Expired {} abandoned booking(s), seats released", overdue.size());
        }
    }

    // ---------- helpers ----------

    private void expire(Booking booking) {
        releaseSeats(booking);
        booking.setStatus(BookingStatus.EXPIRED);
        bookings.save(booking);
    }

    private void releaseSeats(Booking booking) {
        var held = reservations.findByBookingId(booking.getId());
        seatLocks.release(booking.getShowId(),
                held.stream().map(SeatReservation::getSeatLabel).toList(),
                booking.getBookingCode());
        reservations.deleteByBookingId(booking.getId());
    }

    /**
     * Ownership check on every access. Returns 404 (not 403) for someone else's
     * booking - WHY: 403 confirms the booking exists and invites probing ids;
     * 404 reveals nothing. Standard practice for user-owned resources.
     */
    private Booking findOwned(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found: " + bookingId));
        if (!booking.getUserId().equals(userId)) {
            throw new NotFoundException("Booking not found: " + bookingId);
        }
        return booking;
    }

    private String generateBookingCode() {
        StringBuilder sb = new StringBuilder("GTX-");
        for (int i = 0; i < 6; i++) {
            sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
