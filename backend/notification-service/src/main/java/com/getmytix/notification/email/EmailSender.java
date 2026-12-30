package com.getmytix.notification.email;

/**
 * Email delivery abstraction. WHY: notification logic (what to say) is separate
 * from transport (SMTP/SES/SendGrid). Dev logs emails; production plugs a real
 * provider without touching the service. Same pattern as PaymentGateway.
 */
public interface EmailSender {
    void send(Long userId, String subject, String body);
}
