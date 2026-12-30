package com.getmytix.payment.dto;

import com.getmytix.payment.entity.Payment;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentDtos {
    private PaymentDtos() { }

    /**
     * idempotencyKey: a UUID the CLIENT generates once per checkout attempt and
     * reuses on retries. Same key -> same payment, never a second charge.
     */
    public record PaymentRequest(
            @NotNull Long bookingId,
            @NotNull @DecimalMin(value = "0.01", message = "must be positive") BigDecimal amount,
            @NotBlank String method,
            @NotBlank @Size(max = 100) String idempotencyKey,
            @Pattern(regexp = "\\d{4}", message = "must be 4 digits") String cardLast4) { }

    public record PaymentResponse(Long id, Long bookingId, Long userId, BigDecimal amount,
                                  BigDecimal commission, BigDecimal organizerAmount,
                                  Payment.Status status, String transactionRef, String method,
                                  String failureReason, String idempotencyKey, Instant createdAt) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getBookingId(), p.getUserId(), p.getAmount(),
                    p.getCommission(), p.getOrganizerAmount(), p.getStatus(), p.getTransactionRef(),
                    p.getMethod(), p.getFailureReason(), p.getIdempotencyKey(), p.getCreatedAt());
        }
    }
}
