package com.getmytix.booking.entity;

/**
 * Booking lifecycle:
 *   PENDING --payment success--> CONFIRMED
 *   PENDING --5 min timeout----> EXPIRED   (seats released)
 *   PENDING/CONFIRMED --user---> CANCELLED (seats released)
 */
public enum BookingStatus { PENDING, CONFIRMED, CANCELLED, EXPIRED }
