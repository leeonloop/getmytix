package com.getmytix.payment.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One payment attempt. idempotencyKey is UNIQUE - the database-level guarantee
 * behind "retrying a payment never charges twice" (see PaymentService).
 * commission/organizerAmount are stored, not recomputed later: the split that
 * applied at charge time is the financial record, even if rates change later.
 */
@Entity
@Table(name = "payments")
public class Payment {
    public enum Status { SUCCESS, FAILED, REFUNDED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(nullable = false) private Long bookingId;
    @Column(nullable = false) private Long userId;

    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal commission;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal organizerAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private String transactionRef;
    private String method;      // CARD / UPI / NETBANKING / WALLET
    private String failureReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Payment() { }

    public Payment(String idempotencyKey, Long bookingId, Long userId, BigDecimal amount,
                   BigDecimal commission, BigDecimal organizerAmount, Status status,
                   String transactionRef, String method, String failureReason) {
        this.idempotencyKey = idempotencyKey; this.bookingId = bookingId; this.userId = userId;
        this.amount = amount; this.commission = commission; this.organizerAmount = organizerAmount;
        this.status = status; this.transactionRef = transactionRef; this.method = method;
        this.failureReason = failureReason;
    }

    public Long getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getBookingId() { return bookingId; }
    public Long getUserId() { return userId; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getCommission() { return commission; }
    public BigDecimal getOrganizerAmount() { return organizerAmount; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getTransactionRef() { return transactionRef; }
    public String getMethod() { return method; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
}
