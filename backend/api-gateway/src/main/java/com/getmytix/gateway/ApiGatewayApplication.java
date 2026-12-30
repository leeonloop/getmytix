package com.getmytix.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Single entry point for all clients (port 8080).
 * WHY a gateway: the frontend talks to ONE origin, so CORS, routing and (later)
 * rate limiting / request logging live in one place instead of in every service.
 * Routes themselves are declared in application.yml - config, not code, so they
 * can change per environment without recompiling.
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
