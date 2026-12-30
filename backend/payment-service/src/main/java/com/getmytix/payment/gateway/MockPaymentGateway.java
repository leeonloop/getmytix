package com.getmytix.payment.gateway;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Demo gateway (default profile): succeeds except for the documented test
 * triggers, so the full booking flow works with zero external accounts.
 *   amount <= 0        -> failure (invalid)
 *   card ending 0000   -> failure (simulates a declined card)
 * It must NEVER run in production - hence the real gateway is a separate
 * profile, and this class is excluded when "razorpay" is active.
 */
@Component
@Profile("!razorpay")
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public ChargeResult charge(BigDecimal amount, String method, String cardLast4) {
        if (amount == null || amount.signum() <= 0) {
            return ChargeResult.failure("Invalid amount");
        }
        if ("0000".equals(cardLast4)) {
            return ChargeResult.failure("Card declined by issuing bank (demo trigger)");
        }
        return ChargeResult.success("mock_txn_" + UUID.randomUUID().toString().substring(0, 12));
    }

    @Override
    public ChargeResult refund(String transactionRef, BigDecimal amount) {
        return ChargeResult.success("mock_refund_" + UUID.randomUUID().toString().substring(0, 12));
    }
}
