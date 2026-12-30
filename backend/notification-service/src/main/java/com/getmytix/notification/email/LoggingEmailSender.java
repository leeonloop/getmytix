package com.getmytix.notification.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default sender: logs instead of sending, so dev/demo needs no SMTP account
 * and no real user ever gets a test email. To go live: add spring-boot-starter-mail,
 * implement this interface with JavaMailSender (or SES/SendGrid SDK), and mark
 * that bean @Primary or profile-gate this one.
 */
@Component
public class LoggingEmailSender implements EmailSender {
    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(Long userId, String subject, String body) {
        log.info("EMAIL (logging sender) to userId={} subject='{}' body='{}'", userId, subject, body);
    }
}
