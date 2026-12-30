package com.getmytix.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Owns money movement: charges, commission split, refunds. Idempotent by design. */
@SpringBootApplication(scanBasePackages = "com.getmytix")
public class PaymentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
