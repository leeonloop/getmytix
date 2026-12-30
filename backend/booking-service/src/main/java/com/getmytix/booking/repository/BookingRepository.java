package com.getmytix.booking.repository;

import com.getmytix.booking.entity.Booking;
import com.getmytix.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Booking> findByBookingCode(String bookingCode);
    /** Used by the expiry job: abandoned PENDING bookings past their deadline. */
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, Instant cutoff);
}
