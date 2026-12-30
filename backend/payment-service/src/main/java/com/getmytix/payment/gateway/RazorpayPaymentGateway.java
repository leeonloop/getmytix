package com.getmytix.payment.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Razorpay integration point (profile "razorpay").
 *
 * Deliberately NOT a fake success: if this profile is selected without real
 * keys, it throws immediately. Silently "succeeding" payments that never moved
 * money is the most dangerous bug a payment service can have.
 *
 * To go live:
 *   1. Add dependency com.razorpay:razorpay-java and create RazorpayClient(keyId, keySecret).
 *   2. charge(): create a Razorpay Order (amount in paise = amount x 100,
 *      currency INR, receipt = bookingId), return its id as transactionRef;
 *      the frontend opens Razorpay Checkout with that order id, and a webhook
 *      (payment.captured) - verified with the webhook secret - marks SUCCESS.
 *      Never trust the browser's "payment done" callback alone.
 *   3. refund(): client.payments.refund(transactionRef, amount in paise).
 *   4. Set RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET env vars (test keys first).
 */
@Component
@Profile("razorpay")
public class RazorpayPaymentGateway implements PaymentGateway {

    private final String keyId;
    private final String keySecret;

    public RazorpayPaymentGateway(@Value("${payment.razorpay.key-id:}") String keyId,
                                  @Value("${payment.razorpay.key-secret:}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    @Override
    public ChargeResult charge(BigDecimal amount, String method, String cardLast4) {
        requireKeys();
        throw new UnsupportedOperationException(
                "Razorpay charge not wired yet - see class Javadoc for the integration steps");
    }

    @Override
    public ChargeResult refund(String transactionRef, BigDecimal amount) {
        requireKeys();
        throw new UnsupportedOperationException(
                "Razorpay refund not wired yet - see class Javadoc for the integration steps");
    }

    private void requireKeys() {
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            throw new IllegalStateException(
                    "razorpay profile active but RAZORPAY_KEY_ID/RAZORPAY_KEY_SECRET are not set");
        }
    }
}
