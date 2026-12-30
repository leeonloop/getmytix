package com.getmytix.payment;

import com.getmytix.common.BusinessException;
import com.getmytix.payment.dto.PaymentDtos.*;
import com.getmytix.payment.entity.Payment;
import com.getmytix.payment.repository.PaymentRepository;
import com.getmytix.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/** Idempotency + commission + refund: the money guarantees. */
@SpringBootTest
class PaymentServiceTest {

    @Autowired PaymentService payments;
    @Autowired PaymentRepository repo;

    private PaymentRequest req(String key, String amount, String cardLast4) {
        return new PaymentRequest(100L, new BigDecimal(amount), "CARD", key, cardLast4);
    }

    @Test
    void successfulPaymentSplitsCommission() {
        var res = payments.pay(1L, req(UUID.randomUUID().toString(), "1000", "1234"));
        assertThat(res.status()).isEqualTo(Payment.Status.SUCCESS);
        assertThat(res.commission()).isEqualByComparingTo("100.00");       // 10%
        assertThat(res.organizerAmount()).isEqualByComparingTo("900.00");  // 90%
        assertThat(res.transactionRef()).isNotBlank();
    }

    @Test
    void commissionRoundsToPaise() {
        var res = payments.pay(1L, req(UUID.randomUUID().toString(), "999", "1234"));
        assertThat(res.commission()).isEqualByComparingTo("99.90");
        assertThat(res.organizerAmount()).isEqualByComparingTo("899.10");
    }

    @Test
    void sameIdempotencyKeyReturnsSamePaymentAndChargesOnce() {
        String key = UUID.randomUUID().toString();
        long before = repo.count();
        var first = payments.pay(1L, req(key, "500", "1234"));
        var retry = payments.pay(1L, req(key, "500", "1234")); // double-tap / network retry
        assertThat(retry.id()).isEqualTo(first.id());
        assertThat(repo.count()).isEqualTo(before + 1); // exactly ONE payment row
    }

    @Test
    void declinedCardFails() {
        var res = payments.pay(1L, req(UUID.randomUUID().toString(), "500", "0000"));
        assertThat(res.status()).isEqualTo(Payment.Status.FAILED);
        assertThat(res.failureReason()).contains("declined");
    }

    @Test
    void refundSuccessfulPayment() {
        var paid = payments.pay(1L, req(UUID.randomUUID().toString(), "750", "1234"));
        var refunded = payments.refund(1L, paid.id());
        assertThat(refunded.status()).isEqualTo(Payment.Status.REFUNDED);
        // Refund again -> idempotent, still REFUNDED.
        assertThat(payments.refund(1L, paid.id()).status()).isEqualTo(Payment.Status.REFUNDED);
    }

    @Test
    void refundFailedPaymentIsConflict() {
        var failed = payments.pay(1L, req(UUID.randomUUID().toString(), "750", "0000"));
        assertThatThrownBy(() -> payments.refund(1L, failed.id()))
                .isInstanceOf(BusinessException.class);
    }
}
