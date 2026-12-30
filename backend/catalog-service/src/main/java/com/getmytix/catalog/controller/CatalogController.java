package com.getmytix.catalog.controller;

import com.getmytix.catalog.dto.CatalogDtos.*;
import com.getmytix.catalog.entity.EventType;
import com.getmytix.catalog.service.CatalogService;
import com.getmytix.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * One controller, three audiences - separated by URL prefix so the security
 * config can guard them differently:
 *   /api/events|shows|venues  public browsing (no login needed to look)
 *   /api/admin/**             ADMIN only
 *   /api/organizer/**         ORGANIZER (or ADMIN) only, scoped to own listings
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    // ---- public ----
    @GetMapping("/events")
    public PageResponse<EventResponse> events(
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalog.listEvents(type, city, search, page, size);
    }

    @GetMapping("/events/{id}")
    public EventResponse event(@PathVariable Long id) {
        return catalog.getEvent(id);
    }

    @GetMapping("/venues")
    public List<VenueResponse> venues() {
        return catalog.listVenues();
    }

    @GetMapping("/shows")
    public List<ShowResponse> shows(@RequestParam Long eventId) {
        return catalog.showsForEvent(eventId);
    }

    @GetMapping("/shows/{id}")
    public ShowResponse show(@PathVariable Long id) {
        return catalog.getShow(id);
    }

    @GetMapping("/shows/{id}/seats")
    public SeatMapResponse seats(@PathVariable Long id) {
        return catalog.seatMap(id);
    }

    // ---- admin ----
    @PostMapping("/admin/events")
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody EventRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createEvent(req, null));
    }

    @PostMapping("/admin/venues")
    public ResponseEntity<VenueResponse> createVenue(@Valid @RequestBody VenueRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createVenue(req));
    }

    @PostMapping("/admin/shows")
    public ResponseEntity<ShowResponse> createShow(@Valid @RequestBody ShowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createShow(req));
    }

    @GetMapping("/admin/stats")
    public AdminStats adminStats() {
        return catalog.adminStats();
    }

    // ---- organizer ----
    @PostMapping("/organizer/events")
    public ResponseEntity<EventResponse> createOwnEvent(@Valid @RequestBody EventRequest req,
                                                        Authentication auth) {
        // organizerId comes from the JWT, never from the request body - otherwise
        // an organizer could create listings in someone else's name.
        Long organizerId = Long.valueOf(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(catalog.createEvent(req, organizerId));
    }

    @GetMapping("/organizer/stats")
    public OrganizerStats organizerStats(Authentication auth) {
        return catalog.organizerStats(Long.valueOf(auth.getName()));
    }
}
