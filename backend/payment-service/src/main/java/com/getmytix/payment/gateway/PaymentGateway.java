package com.getmytix.payment.gateway;

import java.math.BigDecimal;

/**
 * Abstraction over the actual money mover (Razorpay/Stripe/...).
 * WHY an interface: payment-service logic (idempotency, commission, refunds)
 * must not depend on one vendor's SDK. Mock for dev/demo, Razorpay in prod -
 * swapping is a profile change, and tests can fake failures deterministically.
 * Note: real card numbers NEVER touch our servers (PCI DSS) - the gateway's
 * hosted checkout collects them; we only receive a token/reference.
 */
public interface PaymentGateway {

    record ChargeResult(boolean success, String transactionRef, String failureReason) {
        public static ChargeResult success(String ref) {
            return new ChargeResult(true, ref, null);
        }
        public static ChargeResult failure(String reason) {
            return new ChargeResult(false, null, reason);
        }
    }

    /**
     * @param cardLast4 last 4 digits if known (demo failure trigger); real
     *                  gateways receive a payment token instead of card data
     */
    ChargeResult charge(BigDecimal amount, String method, String cardLast4);

    ChargeResult refund(String transactionRef, BigDecimal amount);
}
