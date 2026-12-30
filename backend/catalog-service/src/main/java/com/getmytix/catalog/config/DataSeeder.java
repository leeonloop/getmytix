package com.getmytix.catalog.config;

import com.getmytix.catalog.dto.CatalogDtos.*;
import com.getmytix.catalog.entity.EventType;
import com.getmytix.catalog.repository.EventRepository;
import com.getmytix.catalog.service.CatalogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Realistic demo catalogue for Bangalore + Hyderabad so the app looks alive on
 * first run. Idempotent (skips if events already exist) and switchable off with
 * catalog.seed.enabled=false. It goes through CatalogService.createShow so seed
 * data exercises exactly the same seat-generation path as the admin API.
 * All venue/event names are invented - no real trademarks.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedCatalog(CatalogService catalog, EventRepository events,
                                  @Value("${catalog.seed.enabled:true}") boolean enabled) {
        return args -> {
            if (!enabled || events.count() > 0) {
                return;
            }
            // ---- venues ----
            var starlight = catalog.createVenue(new VenueRequest(
                    "Starlight Cinemas Whitefield", "Bangalore", "ITPL Main Road, Whitefield"));
            var grandOrion = catalog.createVenue(new VenueRequest(
                    "Grand Cinema City Centre", "Bangalore", "MG Road"));
            var arena = catalog.createVenue(new VenueRequest(
                    "Arena Convention Centre", "Hyderabad", "HITEC City"));
            var lakeside = catalog.createVenue(new VenueRequest(
                    "Lakeside Amphitheatre", "Bangalore", "Outer Ring Road, Bellandur"));
            var pearl = catalog.createVenue(new VenueRequest(
                    "Pearl City Cinemas Banjara Hills", "Hyderabad", "Road No. 12, Banjara Hills"));

            // ---- events: 3 movies, 2 events, 2 concerts ----
            var movie1 = catalog.createEvent(new EventRequest(EventType.MOVIE,
                    "Monsoon Heist", "A retired safecracker is pulled back for one last job during Mumbai's wildest monsoon.",
                    "Bangalore", "Hindi", "Thriller", 148, 8.4,
                    "https://placehold.co/600x900/1e3a5f/ffffff?text=Monsoon+Heist"), null);
            var movie2 = catalog.createEvent(new EventRequest(EventType.MOVIE,
                    "The Last Local Train", "Two strangers keep meeting on the 11:42 local - a quiet story about timing and second chances.",
                    "Bangalore", "Kannada", "Romance", 132, 8.9,
                    "https://placehold.co/600x900/5f1e3a/ffffff?text=Last+Local+Train"), null);
            var movie3 = catalog.createEvent(new EventRequest(EventType.MOVIE,
                    "Rocket Raja", "A small-town inventor builds a rocket to win back his village's pride.",
                    "Hyderabad", "Telugu", "Comedy", 155, 7.8,
                    "https://placehold.co/600x900/3a5f1e/ffffff?text=Rocket+Raja"), null);
            var event1 = catalog.createEvent(new EventRequest(EventType.EVENT,
                    "Bangalore Food Truck Festival", "40+ food trucks, live kitchens and a dessert lane by the lake.",
                    "Bangalore", "English", "Food Festival", 480, 8.1,
                    "https://placehold.co/600x900/8a4b12/ffffff?text=Food+Truck+Fest"), null);
            var event2 = catalog.createEvent(new EventRequest(EventType.EVENT,
                    "Hyderabad Tech & Design Expo", "Product demos, design talks and a startup showcase.",
                    "Hyderabad", "English", "Expo", 540, 8.6,
                    "https://placehold.co/600x900/123a8a/ffffff?text=Tech+Expo"), null);
            var concert1 = catalog.createEvent(new EventRequest(EventType.CONCERT,
                    "Sufi Night Live", "An evening of sufi and Bollywood ballads under the open sky.",
                    "Bangalore", "Hindi", "Sufi / Bollywood", 180, 9.2,
                    "https://placehold.co/600x900/4b128a/ffffff?text=Sufi+Night"), null);
            var concert2 = catalog.createEvent(new EventRequest(EventType.CONCERT,
                    "Deccan Rock Fest", "Five indie rock bands, one massive stage.",
                    "Hyderabad", "English", "Rock", 300, 8.8,
                    "https://placehold.co/600x900/8a1212/ffffff?text=Deccan+Rock"), null);

            // ---- shows over the next 7 days ----
            // Cinema layout: PREMIUM rows A-C, GOLD D-H, SILVER I-L, 12 seats/row.
            List<CategoryRequest> cinema = List.of(
                    new CategoryRequest("PREMIUM", new BigDecimal("450"), true,
                            List.of("A", "B", "C"), 12, null),
                    new CategoryRequest("GOLD", new BigDecimal("320"), true,
                            List.of("D", "E", "F", "G", "H"), 12, null),
                    new CategoryRequest("SILVER", new BigDecimal("220"), true,
                            List.of("I", "J", "K", "L"), 12, null));
            // Concert zones: general admission, capacity only.
            List<CategoryRequest> concertZones = List.of(
                    new CategoryRequest("VIP", new BigDecimal("2999"), false, null, null, 200),
                    new CategoryRequest("GOLD", new BigDecimal("1499"), false, null, null, 800),
                    new CategoryRequest("GENERAL", new BigDecimal("799"), false, null, null, 2000));
            List<CategoryRequest> expoPass = List.of(
                    new CategoryRequest("STANDARD", new BigDecimal("499"), false, null, null, 1500),
                    new CategoryRequest("PREMIUM PASS", new BigDecimal("1299"), false, null, null, 300));

            LocalDate today = LocalDate.now();
            // Movies: two shows a day-ish across venues/times
            addShow(catalog, movie1.id(), starlight.id(), at(today, 1, 18, 30), cinema);
            addShow(catalog, movie1.id(), grandOrion.id(), at(today, 2, 21, 0), cinema);
            addShow(catalog, movie2.id(), starlight.id(), at(today, 1, 15, 0), cinema);
            addShow(catalog, movie2.id(), grandOrion.id(), at(today, 3, 19, 45), cinema);
            addShow(catalog, movie3.id(), pearl.id(), at(today, 1, 19, 0), cinema);
            addShow(catalog, movie3.id(), pearl.id(), at(today, 4, 22, 15), cinema);
            // Events / concerts
            addShow(catalog, event1.id(), lakeside.id(), at(today, 5, 11, 0), expoPass);
            addShow(catalog, event2.id(), arena.id(), at(today, 6, 9, 30), expoPass);
            addShow(catalog, concert1.id(), lakeside.id(), at(today, 6, 19, 0), concertZones);
            addShow(catalog, concert2.id(), arena.id(), at(today, 7, 17, 30), concertZones);

            log.info("Seeded catalogue: 7 events, 5 venues, 10 shows (Bangalore/Hyderabad)");
        };
    }

    private LocalDateTime at(LocalDate today, int plusDays, int hour, int minute) {
        return LocalDateTime.of(today.plusDays(plusDays), LocalTime.of(hour, minute));
    }

    private void addShow(CatalogService catalog, Long eventId, Long venueId,
                         LocalDateTime start, List<CategoryRequest> categories) {
        catalog.createShow(new ShowRequest(eventId, venueId, start, categories));
    }
}
