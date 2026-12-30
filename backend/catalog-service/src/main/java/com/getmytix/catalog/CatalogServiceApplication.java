package com.getmytix.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Owns the catalogue: events, venues, shows and seat layouts (read-heavy service). */
@SpringBootApplication(scanBasePackages = "com.getmytix")
public class CatalogServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatalogServiceApplication.class, args);
    }
}
