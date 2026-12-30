package com.getmytix.payment.service;

import com.getmytix.common.BusinessException;
import com.getmytix.common.NotFoundException;
import com.getmytix.payment.dto.PaymentDtos.*;
import com.getmytix.payment.entity.Payment;
import com.getmytix.payment.gateway.PaymentGateway;
import com.getmytix.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Payment logic. The headline property is IDEMPOTENCY: networks retry, users
 * double-tap "Pay", load balancers resend - none of that may charge twice.
 * Mechanism: client-supplied idempotencyKey + unique DB constraint + return the
 * existing payment when the key repeats.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final BigDecimal commissionPercent;

    public PaymentService(PaymentRepository payments, PaymentGateway gateway,
                          @Value("${payment.commission-percent:10}") BigDecimal commissionPercent) {
        this.payments = payments;
        this.gateway = gateway;
        this.commissionPercent = commissionPercent;
    }

    @Transactional
    public PaymentResponse pay(Long userId, PaymentRequest req) {
        // Idempotency check FIRST: a retry returns the original result untouched,
        // even if the retried request body differs slightly.
        var existing = payments.findByIdempotencyKey(req.idempotencyKey());
        if (existing.isPresent()) {
            log.info("Idempotent replay for key={} -> payment {}", req.idempotencyKey(),
                    existing.get().getId());
            return PaymentResponse.from(existing.get());
        }

        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        // Commission split: platform keeps commissionPercent, organizer gets rest.
        // HALF_UP to 2 decimals = normal currency rounding (paise).
        BigDecimal commission = amount.multiply(commissionPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal organizerAmount = amount.subtract(commission);

        PaymentGateway.ChargeResult result = gateway.charge(amount, req.method(), req.cardLast4());
        Payment payment = new Payment(req.idempotencyKey(), req.bookingId(), userId, amount,
                commission, organizerAmount,
                result.success() ? Payment.Status.SUCCESS : Payment.Status.FAILED,
                result.transactionRef(), req.method(), result.failureReason());
        try {
            payments.save(payment);
        } catch (DataIntegrityViolationException e) {
            // Two identical requests raced past the check above; the unique
            // constraint caught it. Return the winner instead of erroring.
            return payments.findByIdempotencyKey(req.idempotencyKey())
                    .map(PaymentResponse::from)
                    .orElseThrow(() -> e);
        }
        log.info("Payment {} booking={} amount={} status={}",
                payment.getId(), req.bookingId(), amount, payment.getStatus());
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse refund(Long userId, Long paymentId) {
        Payment payment = findOwned(userId, paymentId);
        if (payment.getStatus() == Payment.Status.REFUNDED) {
            return PaymentResponse.from(payment); // idempotent refund
        }
        if (payment.getStatus() != Payment.Status.SUCCESS) {
            throw BusinessException.conflict("Only a successful payment can be refunded");
        }
        PaymentGateway.ChargeResult result = gateway.refund(payment.getTransactionRef(), payment.getAmount());
        if (!result.success()) {
            throw BusinessException.conflict("Refund failed: " + result.failureReason());
        }
        payment.setStatus(Payment.Status.REFUNDED);
        payments.save(payment);
        log.info("Refunded payment {} amount={}", payment.getId(), payment.getAmount());
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(Long userId, Long paymentId) {
        return PaymentResponse.from(findOwned(userId, paymentId));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> myPayments(Long userId) {
        return payments.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(PaymentResponse::from).toList();
    }

    /** 404 for other users' payments - same no-probing rationale as bookings. */
    private Payment findOwned(Long userId, Long paymentId) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new NotFoundException("Payment not found: " + paymentId));
        if (!payment.getUserId().equals(userId)) {
            throw new NotFoundException("Payment not found: " + paymentId);
        }
        return payment;
    }
}
