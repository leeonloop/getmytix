package com.getmytix.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Owns user notifications (in-app inbox + email). Consumes booking events from
 * Kafka in the kafka profile; REST endpoints serve the inbox either way.
 */
@SpringBootApplication(scanBasePackages = "com.getmytix")
public class NotificationServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
