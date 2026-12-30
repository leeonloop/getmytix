package com.getmytix.user.config;

import com.getmytix.common.Role;
import com.getmytix.user.entity.AppUser;
import com.getmytix.user.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds demo accounts so reviewers can log in immediately (one per role).
 * Idempotent: only runs when the table is empty, so restarts never duplicate
 * or overwrite real users. In a real production deploy these would be created
 * by an ops script and the passwords rotated - they are demo credentials.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedUsers(AppUserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (users.count() > 0) {
                return;
            }
            users.save(new AppUser("admin@getmytix.in", encoder.encode("Admin@123"), "GETMYTIX Admin", Role.ADMIN));
            users.save(new AppUser("organizer@getmytix.in", encoder.encode("Organizer@123"), "Demo Organizer", Role.ORGANIZER));
            users.save(new AppUser("user@getmytix.in", encoder.encode("User@123"), "Demo User", Role.USER));
            log.info("Seeded demo accounts: admin@ / organizer@ / user@getmytix.in");
        };
    }
}
