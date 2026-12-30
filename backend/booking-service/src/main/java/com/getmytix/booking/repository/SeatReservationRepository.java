package com.getmytix.booking.repository;

import com.getmytix.booking.entity.SeatReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SeatReservationRepository extends JpaRepository<SeatReservation, Long> {
    List<SeatReservation> findByShowIdAndSeatLabelIn(Long showId, Collection<String> seatLabels);
    List<SeatReservation> findByBookingId(Long bookingId);
    void deleteByBookingId(Long bookingId);
}
