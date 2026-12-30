package com.getmytix.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Owns identity: registration, login, JWT issuing.
 * scanBasePackages includes com.getmytix.common so the shared exception handler,
 * JWT filter and JwtUtil beans are picked up without duplicating them per service.
 */
@SpringBootApplication(scanBasePackages = "com.getmytix")
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
