package com.getmytix.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Owns the money-critical flow: seat locking, booking lifecycle, expiry.
 * @EnableScheduling runs the job that releases seats from abandoned checkouts.
 */
@SpringBootApplication(scanBasePackages = "com.getmytix")
@EnableScheduling
public class BookingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
