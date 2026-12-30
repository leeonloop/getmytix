package com.getmytix.booking.controller;

import com.getmytix.booking.dto.BookingDtos.*;
import com.getmytix.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * All booking endpoints require login (enforced in SecurityConfig): anonymous
 * seat-locking would let bots block inventory for free.
 * userId always comes from the JWT, never the request body.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/lock")
    public ResponseEntity<BookingResponse> lock(@Valid @RequestBody LockRequest req,
                                                Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.lock(userId(auth), req));
    }

    @PostMapping("/{id}/confirm")
    public BookingResponse confirm(@PathVariable Long id, @Valid @RequestBody ConfirmRequest req,
                                   Authentication auth) {
        return bookingService.confirm(userId(auth), id, req.paymentId());
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, Authentication auth) {
        return bookingService.cancel(userId(auth), id);
    }

    @GetMapping("/my")
    public List<BookingResponse> my(Authentication auth) {
        return bookingService.myBookings(userId(auth));
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id, Authentication auth) {
        return bookingService.get(userId(auth), id);
    }

    private Long userId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }
}
